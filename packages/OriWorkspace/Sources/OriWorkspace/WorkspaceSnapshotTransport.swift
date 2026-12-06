// Определяет передачу снимков отдельно от логики применения их содержимого.

import Foundation

public struct WorkspaceSnapshotRequest: Codable, Equatable, Sendable {
    public let requestID: UUID
    public let requesterDeviceID: UUID
    public let minimumCursor: Int64
    public let expiresAt: String
}

public struct WorkspaceSnapshotOffer: Codable, Equatable, Sendable {
    public let requestID: UUID
    public let snapshotID: UUID
    public let donorDeviceID: UUID
    public let keyEpoch: Int64
    public let relayCursor: Int64
    public let byteCount: Int
    public let chunkCount: Int
    public let digest: String
    public let packetSignature: Data
    public let signature: Data

    // Определяет результат `proofIDs` по `workspaceID`.
    func proofIDs(workspaceID: UUID) -> [UUID] { [workspaceID, requestID, snapshotID, donorDeviceID] }
    var proofValues: [Data] {
        [keyEpoch, relayCursor, Int64(byteCount), Int64(chunkCount)].map(WorkspaceDeviceKeys.integer)
            + [Data(digest.utf8), packetSignature]
    }
    // Определяет результат `signed` по `signature`.
    func signed(_ signature: Data) -> Self {
        Self(requestID: requestID, snapshotID: snapshotID, donorDeviceID: donorDeviceID, keyEpoch: keyEpoch,
             relayCursor: relayCursor, byteCount: byteCount, chunkCount: chunkCount, digest: digest,
             packetSignature: packetSignature, signature: signature)
    }
    // Возвращает пакет данных по `workspaceID`.
    func packet(workspaceID: UUID, ciphertext: Data) -> WorkspaceEncryptedPacket {
        .init(kind: .snapshot, workspaceID: workspaceID, originDeviceID: donorDeviceID, changeID: snapshotID,
              sequence: 0, keyEpoch: keyEpoch, ciphertext: ciphertext, signature: packetSignature)
    }
}

public struct WorkspaceSnapshotStatus: Codable, Equatable, Sendable {
    public let request: WorkspaceSnapshotRequest
    public let offer: WorkspaceSnapshotOffer?
}

public protocol WorkspaceSnapshotTransport: Sendable {
    // Запрашивает транспорт.
    func request(id: UUID, minimumCursor: Int64) async throws -> WorkspaceSnapshotStatus
    // Возвращает статус по `id`.
    func status(id: UUID) async throws -> WorkspaceSnapshotStatus
    // Возвращает `pending` для `WorkspaceSnapshotTransport`.
    func pending() async throws -> [WorkspaceSnapshotRequest]
    // Публикует транспорт.
    func publish(_ offer: WorkspaceSnapshotOffer) async throws
}

public struct WorkspaceCloudSnapshotTransport: WorkspaceSnapshotTransport {
    private let http: WorkspaceCloudHTTP
    private let authorization: any WorkspaceCloudAuthorization
    // Создаёт `WorkspaceCloudSnapshotTransport` с указанными значениями `http`, `authorization`.
    public init(http: WorkspaceCloudHTTP, authorization: any WorkspaceCloudAuthorization) { self.http = http; self.authorization = authorization }
    // Запрашивает транспорт.
    public func request(id: UUID, minimumCursor: Int64) async throws -> WorkspaceSnapshotStatus {
        struct Input: Encodable { let requestID: UUID; let minimumCursor: Int64 }
        return try await http.request(WorkspaceSnapshotStatus.self, method: "POST", path: ["v1", "relay", "snapshots"],
            body: JSONEncoder().encode(Input(requestID: id, minimumCursor: minimumCursor)), accessToken: authorization.accessToken())
    }
    // Возвращает статус по `id`.
    public func status(id: UUID) async throws -> WorkspaceSnapshotStatus {
        try await http.request(WorkspaceSnapshotStatus.self, method: "GET", path: ["v1", "relay", "snapshots", id.uuidString], accessToken: authorization.accessToken())
    }
    // Получает результат `pending` через сервис.
    public func pending() async throws -> [WorkspaceSnapshotRequest] {
        try await http.request([WorkspaceSnapshotRequest].self, method: "GET", path: ["v1", "relay", "snapshots"], accessToken: authorization.accessToken())
    }
    // Публикует транспорт.
    public func publish(_ offer: WorkspaceSnapshotOffer) async throws {
        try await http.empty(method: "POST", path: ["v1", "relay", "snapshots", "offers"], body: JSONEncoder().encode(offer), accessToken: authorization.accessToken())
    }
}
