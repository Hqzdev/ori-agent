// Отделяет сценарий сопряжения в интерфейсе от реализации на стороне рабочего пространства.

import OriWorkspace
import Foundation

@MainActor
protocol WorkspaceDevicePairingCommands: WorkspaceObservationService {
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
}

@MainActor
protocol WorkspaceDevicePairingProviding {
    var workspacePairing: (any WorkspaceDevicePairingCommands)? { get }
}
