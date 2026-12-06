// Отделяет управление закреплениями от отображения списка сообщений.

import Foundation

@MainActor
protocol WorkspaceMessagePinProviding {
    // Задаёт данные для `setMessagePinned` с учётом `messageID`.
    func setMessagePinned(_ messageID: UUID, pinned: Bool) async throws -> WorkspaceSnapshot
}
