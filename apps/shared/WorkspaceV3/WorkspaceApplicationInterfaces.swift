// Разделяет операции аккаунта, наблюдение за снимком и выполнение команд интерфейса.

import OriDomain
import OriWorkspace
import Foundation

@MainActor
protocol WorkspaceAccountService {
    var isAuthenticated: Bool { get }
    var profile: WorkspaceAccountProfile? { get }
    // Завершает текущую сессию входа.
    func signOut() async throws
}

@MainActor
protocol WorkspaceObservationService {
    // Возвращает `currentSnapshot` для `WorkspaceObservationService`.
    func currentSnapshot() async throws -> WorkspaceSnapshot
    // Возвращает изменения.
    func changes() async -> AsyncStream<Void>
    // Возвращает `presentationState` для `WorkspaceObservationService`.
    func presentationState() async throws -> Data?
    // Сохраняет данные для `savePresentationState` с учётом `data`.
    func savePresentationState(_ data: Data) async throws
}

@MainActor
protocol WorkspaceExecutionService {
    // Передаёт новые значения подписчику по мере их появления.
    func responses(to message: OriV3.Message, profile: OriInferenceProfile?) async throws -> AsyncThrowingStream<OriV3.Message, Error>
    // Отменяет ответ.
    func cancelResponse(in conversationID: UUID) async throws -> WorkspaceSnapshot
    // Останавливает работу `WorkspaceExecutionService`.
    func stopAll() async
}

@MainActor
protocol WorkspaceCommandService: WorkspaceObservationService, WorkspaceExecutionService {
    // Обновляет разговор.
    func updateConversation(_ chat: OriV3.Conversation, title: String?, pinned: Bool?, archived: Bool?, deleting: Bool) async throws -> WorkspaceSnapshot
    // Задаёт данные для `setReaction` с учётом `messageID`.
    func setReaction(messageID: UUID, emoji: String, removed: Bool) async throws -> WorkspaceSnapshot
    // Отмечает данные для `markRead` с учётом `conversationID`.
    func markRead(conversationID: UUID, messageID: UUID) async throws -> WorkspaceSnapshot
    // Удаляет память.
    func deleteMemory(_ memory: OriV3.MemoryEntry) async throws -> WorkspaceSnapshot
    // Создаёт группу.
    func createGroup(commandID: UUID, title: String, agentIDs: [UUID]) async throws -> WorkspaceSnapshot
    // Определяет результат `branchConversation` по `commandID`, `messageID`.
    func branchConversation(commandID: UUID, messageID: UUID, agentID: UUID) async throws -> WorkspaceSnapshot
    // Обновляет группу.
    func updateGroup(_ id: UUID, expectedVersion: Int, title: String, agentIDs: [UUID]) async throws -> WorkspaceSnapshot
    // Возвращает адрес файла по `id`.
    func fileURL(_ id: UUID) async throws -> URL
    // Ставит в очередь результат операции `enqueueDueSchedules`.
    func enqueueDueSchedules() async throws -> WorkspaceSnapshot
    // Запускает данные для `runScheduleManually` с учётом `id`.
    func runScheduleManually(_ id: UUID) async throws -> WorkspaceSnapshot
    // Ищет сообщения.
    func searchMessages(_ query: String) async throws -> [OriV3.Message]
    // Определяет результат `fileText` по `id`.
    func fileText(_ id: UUID) async throws -> String
    // Определяет данные для `resolveConflict` из `selectedID`.
    func resolveConflict(_ selectedID: UUID, displayedIDs: Set<UUID>) async throws -> WorkspaceSnapshot
    // Выгружает сообщение.
    func export(_ message: OriV3.Message, format: WorkspaceExportFormat) async throws -> WorkspaceSnapshot
}

@MainActor
protocol WorkspaceCommandProviding { var workspaceCommands: (any WorkspaceCommandService)? { get } }
