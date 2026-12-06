// Связывает управление MCP-подключениями с реализацией активного рабочего пространства.

import OriAppleIntegrations
import OriWorkspace
import Foundation

@MainActor
protocol WorkspaceMCPProviding {
    // Возвращает `mcpService` для `WorkspaceMCPProviding`.
    func mcpService() async throws -> WorkspaceMCPService
}

extension LocalWorkspaceService: WorkspaceMCPProviding {
    // Получает результат `mcpService` через сервис.
    func mcpService() async throws -> WorkspaceMCPService {
        if let mcp { return mcp }
        let identity = try await context()
        let service = WorkspaceMCPService(repository: repository, identity: identity, credentials: mcpCredentials)
        mcp = service
        return service
    }
    // Получает результат `mcpProvider` через сервис.
    func mcpProvider() async throws -> WorkspaceRefreshingToolProvider {
        let interactions = appleIntegrations.interactions
        let service = try await mcpService()
        let confirm: @Sendable (String, String) async throws -> Bool = { title, details in
            try await interactions.confirm(title: title, details: details)
        }
        return WorkspaceRefreshingToolProvider(initial: try await service.provider(confirm: confirm), reload: {
            try await service.provider(confirm: confirm)
        })
    }
}

extension WorkspaceAccountApplicationService: WorkspaceMCPProviding {
    // Получает результат `mcpService` через сервис.
    func mcpService() async throws -> WorkspaceMCPService {
        guard let workspace = workspaceCommands as? LocalWorkspaceService else { throw WorkspaceServiceError.unavailable }
        return try await workspace.mcpService()
    }
}
