// Описывает платформенные действия, которые рабочее пространство может выполнять с проектами на устройстве.

import OriAppleIntegrations
import OriDomain
import OriWorkspace
import Foundation

nonisolated struct WorkspaceUnavailableNativeExecutor: NativeExecuting {
    // Запрашивает запрос.
    func request(_ request: NativeRequest) async throws -> ChatJSON { throw NativeExecutionError.unavailable }
    // Останавливает работу `WorkspaceUnavailableNativeExecutor`.
    func stopAll() async {}
}

@MainActor
protocol WorkspaceNativeProviding {
    // Возвращает `nativeService` для `WorkspaceNativeProviding`.
    func nativeService() async throws -> WorkspaceNativeService
    // Поручает исполнителю задачу проекта.
    func delegateProjectTask(conversationID: UUID, agentID: UUID, deviceID: UUID, goal: String, projectID: UUID) async throws -> UUID
}
extension LocalWorkspaceService: WorkspaceNativeProviding {
    // Получает результат `nativeService` через сервис.
    func nativeService() async throws -> WorkspaceNativeService {
        if let native { return native }
        let value = WorkspaceNativeService(repository: repository, identity: try await context(), credentials: mcpCredentials,
            files: try await fileService(), makeExecutor: makeNativeExecutor)
        native = value; return value
    }
    // Получает результат `nativeTools` через сервис.
    func nativeTools() async throws -> WorkspaceNativeTools {
        let identity = try await context(), service = try await nativeService(), center = appleIntegrations.interactions
        return WorkspaceNativeTools(service: service, repository: repository, identity: identity) { title, details in try await center.confirm(title: title, details: details) }
    }
    // Поручает исполнителю задачу проекта.
    func delegateProjectTask(conversationID: UUID, agentID: UUID, deviceID: UUID, goal: String, projectID: UUID) async throws -> UUID {
        let identity = try await context(), authority = try requireDeviceAuthority()
        return try await WorkspaceTaskDelegation(repository: repository, identity: identity, authority: authority).create(commandID: UUID(),
            conversationID: conversationID, agentID: agentID, executorID: deviceID, goal: goal, projectID: projectID)
    }
}
extension WorkspaceAccountApplicationService: WorkspaceNativeProviding {
    // Получает результат `nativeService` через сервис.
    func nativeService() async throws -> WorkspaceNativeService {
        guard let local = workspaceCommands as? LocalWorkspaceService else { throw WorkspaceServiceError.unavailable }; return try await local.nativeService()
    }
    // Поручает исполнителю задачу проекта.
    func delegateProjectTask(conversationID: UUID, agentID: UUID, deviceID: UUID, goal: String, projectID: UUID) async throws -> UUID {
        guard let local = workspaceCommands as? LocalWorkspaceService else { throw WorkspaceServiceError.unavailable }
        return try await local.delegateProjectTask(conversationID: conversationID, agentID: agentID, deviceID: deviceID, goal: goal, projectID: projectID)
    }
}
