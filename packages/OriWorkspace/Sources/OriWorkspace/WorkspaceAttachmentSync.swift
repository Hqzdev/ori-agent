// Переносит содержимое вложений отдельно от синхронизации записей о них.

import OriDomain
import CryptoKit
import Foundation

public struct WorkspaceEncryptedFileChunk: Codable, Equatable, Sendable {
    public let blobID: UUID
    public let index: Int
    public let count: Int
    public let ciphertext: Data
    // Собирает исходные данные для `WorkspaceEncryptedFileChunk`, включая `blobID`, `index`,
    // `count`.
    public init(blobID: UUID, index: Int, count: Int, ciphertext: Data) {
        self.blobID = blobID; self.index = index; self.count = count; self.ciphertext = ciphertext
    }
}
public protocol WorkspaceAttachmentTransport: Sendable {
    // Записывает часть данных.
    func put(_ chunk: WorkspaceEncryptedFileChunk) async throws
    // Возвращает транспорт.
    func get(blobID: UUID, index: Int) async throws -> WorkspaceEncryptedFileChunk
}
public struct WorkspaceCloudAttachmentTransport: WorkspaceAttachmentTransport {
    private let http: WorkspaceCloudHTTP
    private let authorization: any WorkspaceCloudAuthorization
    // Создаёт `WorkspaceCloudAttachmentTransport` с указанными значениями `http`, `authorization`.
    public init(http: WorkspaceCloudHTTP, authorization: any WorkspaceCloudAuthorization) { self.http = http; self.authorization = authorization }
    // Записывает часть данных.
    public func put(_ chunk: WorkspaceEncryptedFileChunk) async throws {
        try await http.empty(method: "PUT", path: ["v1", "relay", "blobs"], body: JSONEncoder().encode(chunk), accessToken: authorization.accessToken())
    }
    // Возвращает транспорт.
    public func get(blobID: UUID, index: Int) async throws -> WorkspaceEncryptedFileChunk {
        try await http.request(WorkspaceEncryptedFileChunk.self, method: "GET", path: ["v1", "relay", "blobs", blobID.uuidString, String(index)], accessToken: authorization.accessToken())
    }
}

/// File metadata replicates separately. Interrupted downloads retain only verified ciphertext chunks.
public actor WorkspaceAttachmentSync {
    private let repository: WorkspaceRepository
    private let identity: WorkspaceIdentity
    private let files: WorkspaceFileService
    private let cryptography: WorkspaceSyncCryptography
    private let transport: any WorkspaceAttachmentTransport
    private let cacheDirectory: URL

    // Создаёт `WorkspaceAttachmentSync` с переданными зависимостями для выполнения его операций.
    public init(repository: WorkspaceRepository, identity: WorkspaceIdentity, files: WorkspaceFileService,
                cryptography: WorkspaceSyncCryptography, transport: any WorkspaceAttachmentTransport, cacheDirectory: URL) {
        self.repository = repository; self.identity = identity; self.files = files; self.cryptography = cryptography
        self.transport = transport; self.cacheDirectory = cacheDirectory
    }
    // Проверяет содержимое вложения и отправляет его зашифрованными частями.
    public func upload(artifactID: UUID) async throws {
        let data = try await files.data(for: artifactID)
        // Привязываем вложение к версии ключа до отправки, чтобы получатель знал, чем открыть
        // части.
        let artifact = try await files.bindEncryptionEpoch(cryptography.currentEpoch, artifactID: artifactID)
        let descriptor = try descriptor(artifact)
        guard data.count == descriptor.byteCount, SHA256.hash(data: data).map({ String(format: "%02x", $0) }).joined() == descriptor.hash else {
            throw WorkspaceFileError.integrityMismatch
        }
        for index in 0..<descriptor.chunkCount {
            try _Concurrency.Task.checkCancellation()
            let start = index * WorkspaceAttachmentDescriptor.chunkBytes
            let end = min(data.count, start + WorkspaceAttachmentDescriptor.chunkBytes)
            let ciphertext = try await cryptography.encryptAttachmentChunk(data.subdata(in: start..<end), descriptor: descriptor, index: index)
            try await transport.put(.init(blobID: descriptor.blobID, index: index, count: descriptor.chunkCount, ciphertext: ciphertext))
        }
    }
    // Собирает файл из проверенных частей, используя кэш при повторной загрузке.
    public func download(artifactID: UUID) async throws {
        guard let artifact = try await repository.record(OriV3.Artifact.self, id: artifactID, workspaceID: identity.workspaceID),
              artifact.metadata.ownerId == identity.ownerID else { throw WorkspaceStorageError.missingRecord }
        let descriptor = try descriptor(artifact)
        var data = Data()
        for index in 0..<descriptor.chunkCount {
            try _Concurrency.Task.checkCancellation()
            let cache = try cacheURL(blobID: descriptor.blobID, index: index)
            let ciphertext: Data
            // Повторная загрузка может взять часть из кэша, если она всё ещё проходит проверку
            // целостности.
            if let cached = try readCached(cache),
               (try? await cryptography.decryptAttachmentChunk(cached, descriptor: descriptor, index: index)) != nil {
                ciphertext = cached
            } else {
                let chunk = try await transport.get(blobID: descriptor.blobID, index: index)
                guard chunk.blobID == descriptor.blobID, chunk.index == index, chunk.count == descriptor.chunkCount else { throw WorkspaceSyncError.invalidChange }
                _ = try await cryptography.decryptAttachmentChunk(chunk.ciphertext, descriptor: descriptor, index: index)
                try FileManager.default.createDirectory(at: cache.deletingLastPathComponent(), withIntermediateDirectories: true)
                try chunk.ciphertext.write(to: cache, options: .atomic)
                ciphertext = chunk.ciphertext
            }
            data.append(try await cryptography.decryptAttachmentChunk(ciphertext, descriptor: descriptor, index: index))
        }
        // Кэш нужен для повторной попытки до тех пор, пока собранный файл не принят хранилищем.
        try await files.installDownloaded(data, artifactID: artifactID)
        let folder = try cacheURL(blobID: descriptor.blobID, index: 0).deletingLastPathComponent()
        try? FileManager.default.removeItem(at: folder)
    }
    // Определяет результат `descriptor` по `artifact`.
    private func descriptor(_ artifact: OriV3.Artifact) throws -> WorkspaceAttachmentDescriptor {
        guard let epoch = artifact.encryptionEpoch else { throw WorkspaceSyncError.unknownKeyEpoch }
        return try WorkspaceAttachmentDescriptor(workspaceID: identity.workspaceID, artifactID: artifact.metadata.id,
            hash: artifact.hash, byteCount: artifact.byteCount, keyEpoch: Int64(epoch))
    }
    // Определяет результат `cacheURL` по `blobID`, `index`.
    private func cacheURL(blobID: UUID, index: Int) throws -> URL {
        let root = cacheDirectory.standardizedFileURL.resolvingSymlinksInPath()
        let result = root.appendingPathComponent(blobID.uuidString).appendingPathComponent(String(index)).standardizedFileURL.resolvingSymlinksInPath()
        guard result.path.hasPrefix(root.path + "/") else { throw WorkspaceFileError.unsafePath }
        return result
    }
    // Читает данные для `readCached` с учётом `url`.
    private func readCached(_ url: URL) throws -> Data? {
        guard FileManager.default.fileExists(atPath: url.path) else { return nil }
        let file = try FileHandle(forReadingFrom: url)
        defer { try? file.close() }
        guard let data = try file.read(upToCount: WorkspaceAttachmentDescriptor.chunkBytes + 29), data.count <= WorkspaceAttachmentDescriptor.chunkBytes + 28 else { return nil }
        return data
    }
}
