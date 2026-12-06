// Собирает детали взаимодействия с сообщениями, которые нужны экранам разговора.

import Foundation

nonisolated struct WorkspaceMessageMetadata: Codable, Equatable, Sendable {
    var replyToMessageID: UUID?
    var reaction: String?
    var reactedAt: Date?
}

nonisolated struct WorkspaceChatInteractions: Codable, Equatable, Sendable {
    static let reactions = ["👍", "👎", "❤️", "😂", "😮", "😢", "🔥"]
    var pinnedOrder: [UUID] = []
    var messages: [UUID: WorkspaceMessageMetadata] = [:]
    var unreadMessageIDs: [UUID: Set<UUID>]?
    var manuallyUnreadIDs: Set<UUID>?
    var mutedConversationIDs: Set<UUID>?
    var agentReadMessageIDs: Set<UUID>?

    // Определяет результат `unreadCount` по `conversationID`.
    func unreadCount(in conversationID: UUID) -> Int {
        max(unreadMessageIDs?[conversationID]?.count ?? 0, manuallyUnreadIDs?.contains(conversationID) == true ? 1 : 0)
    }
    // Проверяет условие `isMuted` для `id`.
    func isMuted(_ id: UUID) -> Bool { mutedConversationIDs?.contains(id) == true }
    // Принимает идентификатор сообщения.
    mutating func receive(_ messageID: UUID, in conversationID: UUID) {
        if unreadMessageIDs == nil { unreadMessageIDs = [:] }
        unreadMessageIDs?[conversationID, default: []].insert(messageID)
    }
    // Отмечает данные для `markRead` с учётом `id`.
    mutating func markRead(_ id: UUID) { unreadMessageIDs?[id] = nil; manuallyUnreadIDs?.remove(id) }
    // Отмечает данные для `markUnread` с учётом `id`.
    mutating func markUnread(_ id: UUID) {
        if manuallyUnreadIDs == nil { manuallyUnreadIDs = [] }
        manuallyUnreadIDs?.insert(id)
    }
    // Переключает данные для `toggleMute` с учётом `id`.
    mutating func toggleMute(_ id: UUID) {
        if mutedConversationIDs == nil { mutedConversationIDs = [] }
        if isMuted(id) { mutedConversationIDs?.remove(id) } else { mutedConversationIDs?.insert(id) }
    }
    // Обрабатывает `agentRead` с данными `messageID`.
    mutating func agentRead(_ messageID: UUID) {
        if agentReadMessageIDs == nil { agentReadMessageIDs = [] }
        agentReadMessageIDs?.insert(messageID)
    }
    // Обрабатывает `forgetConversation` с данными `id`.
    mutating func forgetConversation(_ id: UUID) {
        pinnedOrder.removeAll { $0 == id }; markRead(id); mutedConversationIDs?.remove(id)
    }

    // Удаляет сообщения.
    mutating func removeMessages(_ ids: Set<UUID>) {
        agentReadMessageIDs?.subtract(ids)
        for id in ids { messages[id] = nil }
        for (id, metadata) in messages where metadata.replyToMessageID.map(ids.contains) == true {
            messages[id]?.replyToMessageID = nil
        }
    }
}
