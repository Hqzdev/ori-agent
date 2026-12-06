// Готовит данные отдельного сообщения для отображения в общем интерфейсе чата.

import OriDomain

/// Pending assistant records reserve ordering, but only settled messages enter the conversation.
nonisolated enum WorkspaceMessagePresentation {
    // Проверяет условие `isVisible` для `message`.
    static func isVisible(_ message: OriV3.Message) -> Bool {
        guard message.role == .assistant else { return true }
        switch message.delivery {
        case .saved, .waiting_connection, .delivered, .accepted, .running: return false
        default: return !message.content.isEmpty || !message.artifactIds.isEmpty
        }
    }
}
