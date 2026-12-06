// Определяет действия интерфейса над устройствами и ошибки, которые нужно показать пользователю.

import OriWorkspace
import Foundation

@MainActor protocol WorkspaceDeviceCommands: WorkspaceObservationService {
    // Создаёт результат операции `createDeviceInvite`.
    func createDeviceInvite() async throws -> String
    // Запрашивает право на устройство.
    func claimDevice(_ token: String) async throws -> WorkspacePairingClaim
    // Возвращает сведения о переданном `token`.
    func inspectDeviceClaim(_ token: String) async throws -> WorkspacePairingClaim
    // Подтверждает устройство.
    func approveDevice(_ token: String, code: String) async throws -> String
    // Завершает данные для `finishDevicePairing` с учётом `token`.
    func finishDevicePairing(_ token: String) async throws
    // Отзывает данные для `revokePairedDevice` с учётом `id`.
    func revokePairedDevice(_ id: UUID) async throws
    // Поручает исполнителю задачу.
    func delegateTask(conversationID: UUID, agentID: UUID, deviceID: UUID, goal: String) async throws -> UUID
}
@MainActor protocol WorkspaceDeviceProviding { var workspaceDevices: (any WorkspaceDeviceCommands)? { get } }
@MainActor protocol WorkspaceAccountDeleting {
    // Запрашивает результат операции `requestAccountDeletion`.
    func requestAccountDeletion() async throws
    // Подтверждает данные для `confirmAccountDeletion` с учётом `code`.
    func confirmAccountDeletion(code: String) async throws
}

enum WorkspaceAccountDeletionFailure: Error { case localCleanupIncomplete }
