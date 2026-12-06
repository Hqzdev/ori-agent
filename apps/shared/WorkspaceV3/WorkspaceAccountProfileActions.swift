// Описывает отдельные возможности профиля для смены пароля и удаления локальных данных.

import Foundation

@MainActor
protocol WorkspaceAccountPasswordChanging {
    // Запрашивает результат операции `requestPasswordChangeCode`.
    func requestPasswordChangeCode() async throws
    // Меняет пароль.
    func changePassword(code: String, password: String) async throws
}

@MainActor
protocol WorkspaceLocalAccountDeleting {
    // Удаляет результат операции `deleteLocalAccountData`.
    func deleteLocalAccountData() async throws
}
