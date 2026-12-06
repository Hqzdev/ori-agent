// Проверяет подготовку и восстановление резервных данных рабочего пространства.

import OriDomain
import Foundation
import Testing
@testable import OriWorkspace

private actor BackupTestTransport: WorkspaceCloudBackupTransport {
    private var pending: [UUID: WorkspaceCloudBackupManifest] = [:]
    private var parts: [UUID: [Int: Data]] = [:]
    private var committed: [UUID: WorkspaceCloudBackupManifest] = [:]
    private var failCommit = false
    private(set) var begins = 0
    // Фиксирует сбой результат операции `failNextCommit`.
    func failNextCommit() { failCommit = true }
    // Возвращает `manifests` для `BackupTestTransport`.
    func manifests() -> [WorkspaceCloudBackupManifest] { Array(committed.values) }
    // Начинает транспорт.
    func begin(_ manifest: WorkspaceCloudBackupManifest) {
        begins += 1; pending[manifest.snapshotID] = manifest
    }
    // Отправляет транспорт.
    func upload(snapshotID: UUID, part: Int, data: Data) { parts[snapshotID, default: [:]][part] = data }
    // Обрабатывает `commit` с данными `snapshotID`.
    func commit(snapshotID: UUID) throws {
        guard let manifest = pending[snapshotID], parts[snapshotID]?.count == manifest.chunkCount else { throw WorkspaceSyncError.invalidSnapshot }
        committed = committed.filter { $0.value.deviceID != manifest.deviceID }
        committed[snapshotID] = manifest
        if failCommit { failCommit = false; throw URLError(.networkConnectionLost) }
    }
    // Загружает с сервера транспорт.
    func download(snapshotID: UUID, part: Int) throws -> Data {
        guard let bytes = parts[snapshotID]?[part] else { throw WorkspaceSyncError.invalidSnapshot }
        return bytes
    }
}

// Проверяет, что реализация восстанавливает сохранённые данные в сценарии
// `cloudBackupRestoresChatsAndProjectsAndMergesOfflineEdits`.
@Test func cloudBackupRestoresChatsAndProjectsAndMergesOfflineEdits() async throws {
    let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
    defer { cleanupWorkspaceTestStorage(directory) }
    let first = try await workspaceTestRepository(url: directory.appendingPathComponent("first.sqlite"))
    let second = try await workspaceTestRepository(url: directory.appendingPathComponent("second.sqlite"))
    let a = try await first.localIdentity()
    let b = try await second.joinWorkspace(ownerID: a.ownerID, workspaceID: a.workspaceID)
    let transport = BackupTestTransport()
    let backupA = WorkspaceCloudBackup(repository: first, identity: a, transport: transport)
    let backupB = WorkspaceCloudBackup(repository: second, identity: b, transport: transport)
    let chat = WorkspaceChatService(repository: first, identity: a)
    let projectID = UUID()
    let metadata = try OriV3.RecordMetadata(id: projectID, ownerId: a.ownerID, workspaceId: a.workspaceID,
        version: 1, createdAt: Date(), updatedAt: Date())
    let project = try OriV3.Project(metadata: metadata, name: "Saved project", repositoryPath: "/projects/ori")
    try await first.commit(commandID: UUID(), command: Data("create project".utf8), mutations: [WorkspaceRecordMutation(project, expectedVersion: 0)])
    let conversation = try await chat.createConversation(commandID: UUID(), title: "Saved chat", agentID: nil)
    _ = try await chat.sendMessage(commandID: UUID(), conversationID: conversation, content: "Saved in PostgreSQL")
    // Exercise chunking with a snapshot larger than one request frame.
    for _ in 0..<6 { _ = try await chat.sendMessage(commandID: UUID(), conversationID: conversation, content: String(repeating: "a", count: 100_000)) }
    try await backupA.synchronize()
    #expect(await transport.manifests().first!.chunkCount > 1)
    try await backupB.synchronize()
    #expect(try await second.projection(identity: b).messages.count == 7)
    #expect(try await second.record(OriV3.Project.self, id: projectID, workspaceID: b.workspaceID)?.name == "Saved project")
    _ = try await chat.sendMessage(commandID: UUID(), conversationID: conversation, content: "Offline first")
    _ = try await WorkspaceChatService(repository: second, identity: b).sendMessage(commandID: UUID(), conversationID: conversation, content: "Offline second")
    try await backupA.synchronize()
    try await backupB.synchronize()
    try await backupA.synchronize()
    #expect(try await first.projection(identity: a).messages.count == 9)
    #expect(try await second.projection(identity: b).messages.count == 9)
    let uploaded = await transport.begins
    try await backupA.synchronize()
    try await backupA.synchronize()
    #expect(await transport.begins <= uploaded + 1)
    try await first.close(); try await second.close()
}

// Проверяет снимок состояния в сценарии `cloudBackupRetriesTheSameSnapshotAfterLostCommitResponse`.
@Test func cloudBackupRetriesTheSameSnapshotAfterLostCommitResponse() async throws {
    let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
    defer { cleanupWorkspaceTestStorage(directory) }
    let repository = try await workspaceTestRepository(url: directory.appendingPathComponent("retry.sqlite"))
    let identity = try await repository.localIdentity()
    let transport = BackupTestTransport()
    let backup = WorkspaceCloudBackup(repository: repository, identity: identity, transport: transport)
    _ = try await WorkspaceChatService(repository: repository, identity: identity).createConversation(commandID: UUID(), title: "Retry", agentID: nil)
    await transport.failNextCommit()
    await #expect(throws: URLError.self) { try await backup.synchronize() }
    let initial = await transport.manifests().first!.snapshotID
    try await backup.synchronize()
    #expect(await transport.manifests().first!.snapshotID == initial)
    #expect(await transport.begins == 2)
    try await repository.close()
}
