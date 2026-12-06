// Даёт интерфейсу доступ к системным интеграциям через возможности активного рабочего пространства.

import OriAppleIntegrations
import OriDomain
import Foundation

@MainActor
protocol WorkspaceAppleIntegrationProviding {
    var appleIntegrations: AppleIntegrationController { get }
    // Подключает данные для `connectApple` с учётом `plugin`.
    func connectApple(_ plugin: ApplePluginID, resources: [String]) async throws -> WorkspaceSnapshot
    // Определяет данные для `resolveAppleInvocation` из `id`.
    func resolveAppleInvocation(_ id: UUID, succeeded: Bool) async throws -> WorkspaceSnapshot
    // Отключает данные для `disconnectApple` с учётом `connection`.
    func disconnectApple(_ connection: OriV3.Connection) async throws -> WorkspaceSnapshot
}
