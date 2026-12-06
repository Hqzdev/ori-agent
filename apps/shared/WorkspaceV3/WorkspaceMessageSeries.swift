// Группирует сообщения для последовательного отображения в истории разговора.

import OriDomain
import Foundation

/// A reply remains one author series across long tool calls, but never across another speaker or request.
nonisolated enum WorkspaceMessageSeries {
    // Проверяет условие `starts` для `message`.
    static func starts(_ message: OriV3.Message, after previous: OriV3.Message?) -> Bool {
        guard message.role == .assistant else { return false }
        guard let previous else { return true }
        return previous.role != .assistant || previous.authorAgentId != message.authorAgentId
            || previous.commandId != message.commandId || previous.conversationId != message.conversationId
    }
    // Определяет результат `authorIDs` по `messages`.
    static func authorIDs(in messages: [OriV3.Message]) -> Set<UUID> {
        var previous: OriV3.Message?
        return Set(messages.compactMap { message in
            defer { previous = message }
            return starts(message, after: previous) ? message.metadata.id : nil
        })
    }
}
