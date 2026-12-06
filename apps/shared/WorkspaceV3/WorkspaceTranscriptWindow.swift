// Ограничивает объём истории, который интерфейс одновременно держит в ленте разговора.

import OriDomain
import Foundation

/// The view owns its history window. Older records stay persisted and can be revealed or reached by a pin/reply.
struct WorkspaceTranscriptWindow {
    static let pageSize = 80
    private(set) var count = pageSize

    // Возвращает сообщения по `messages`.
    func messages(in messages: [OriV3.Message]) -> ArraySlice<OriV3.Message> { messages.suffix(count) }
    // Проверяет, есть ли сообщения.
    func hasEarlier(in messages: [OriV3.Message]) -> Bool { messages.count > count }
    // Загружает результат операции `loadEarlier`.
    mutating func loadEarlier() { count += Self.pageSize }
    // Сбрасывает работу `WorkspaceTranscriptWindow`.
    mutating func reset() { count = Self.pageSize }
    // Обрабатывает `reveal` с данными `id`, `messages`.
    mutating func reveal(_ id: UUID, in messages: [OriV3.Message]) {
        guard let index = messages.firstIndex(where: { $0.metadata.id == id }) else { return }
        count = max(count, messages.count - index)
    }
    // Обрабатывает `retainPosition` с данными `added`, `followingLatest`.
    mutating func retainPosition(added: Int, followingLatest: Bool) {
        if !followingLatest, added > 0 { count += added }
    }
}
