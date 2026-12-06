// Описывает изменение записи для записи в хранилище и репликации.

import OriDomain
import Foundation

enum WorkspaceCoding {
    // Формирует JSON для сохранения или передачи.
    static func encode<T: Encodable>(_ value: T) throws -> Data {
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.sortedKeys, .withoutEscapingSlashes]
        encoder.dateEncodingStrategy = .iso8601
        return try encoder.encode(value)
    }

    // Читает данные JSON и преобразует их в ожидаемый тип.
    static func decode<T: Decodable>(_ type: T.Type, from data: Data) throws -> T {
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        return try decoder.decode(type, from: data)
    }
}

public struct WorkspaceRecordMutation: Sendable {
    let kind: String
    let id: UUID
    let workspaceID: UUID
    let version: Int
    let expectedVersion: Int
    let payload: String?
    let searchableContent: String?

    // Создаёт `WorkspaceRecordMutation` с указанными значениями `record`, `expectedVersion`.
    public init<T: OriWorkspaceRecord>(_ record: T, expectedVersion: Int) throws {
        // Изменение адресовано одной ожидаемой версии и должно продвинуть номер ровно на один.
        guard let workspaceID = record.metadata.workspaceId, expectedVersion >= 0, expectedVersion < Int.max,
              record.metadata.version == expectedVersion + 1 else { throw WorkspaceStorageError.invalidRecord }
        self.kind = T.recordKind
        self.id = record.metadata.id
        self.workspaceID = workspaceID
        self.version = record.metadata.version
        self.expectedVersion = expectedVersion
        let encoded = try WorkspaceCoding.encode(record)
        guard encoded.count <= 192 * 1024 else { throw WorkspaceStorageError.invalidRecord }
        self.payload = String(decoding: encoded, as: UTF8.self)
        // Полнотекстовый индекс получает тело сообщения. Сериализованные параметры других
        // записей туда не попадают.
        self.searchableContent = (record as? OriV3.Message)?.content
    }

    // Создаёт `WorkspaceRecordMutation` из `record`.
    public init<T: OriWorkspaceRecord>(deleting record: T) throws {
        guard let workspaceID = record.metadata.workspaceId, record.metadata.version < Int.max else { throw WorkspaceStorageError.invalidRecord }
        self.kind = T.recordKind
        self.id = record.metadata.id
        self.workspaceID = workspaceID
        self.version = record.metadata.version + 1
        self.expectedVersion = record.metadata.version
        self.payload = nil
        self.searchableContent = nil
    }
}

/// Local pending change. A relay adapter must encrypt this payload before transport.
public struct PendingWorkspaceChange: Equatable, Sendable {
    public let sequence: Int64
    public let changeID: UUID
    public let commandID: UUID
    public let kind: String
    public let recordID: UUID
    public let version: Int
    public let payload: String?
    public let deleted: Bool
}

public struct WorkspaceIdentity: Codable, Equatable, Sendable {
    public let ownerID: UUID
    public let workspaceID: UUID
    public let deviceID: UUID

    // Создаёт `WorkspaceIdentity` с указанными значениями `ownerID`, `workspaceID`, `deviceID`.
    public init(ownerID: UUID, workspaceID: UUID, deviceID: UUID) {
        self.ownerID = ownerID
        self.workspaceID = workspaceID
        self.deviceID = deviceID
    }
}
