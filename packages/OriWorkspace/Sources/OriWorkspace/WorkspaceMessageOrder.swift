// Задаёт правила позиционирования сообщений при построении истории разговора.

import OriDomain
import Foundation

public enum WorkspaceMessageOrder {
    // Упорядочивает сообщения по сохранённой позиции, с запасным порядком для старых записей.
    public static func ordered(_ messages: [OriV3.Message]) -> [OriV3.Message] {
        // У старых сообщений может не быть позиции в записи. Для них сохраняем порядок входного
        // списка.
        messages.enumerated().map { ($0.element, $0.element.position ?? $0.offset + 1) }.sorted {
            if $0.1 != $1.1 { return $0.1 < $1.1 }
            // При совпавшей позиции идентификатор даёт один порядок на всех устройствах.
            return $0.0.metadata.id.uuidString < $1.0.metadata.id.uuidString
        }.map(\.0)
    }

    // Сравнивает сообщение с отметкой прочтения, чтобы определить, считать ли его новым.
    public static func isAfter(_ message: OriV3.Message, legacyPosition: Int, read: OriV3.ConversationReadPosition?) -> Bool {
        guard let read else { return true }
        let position = message.position ?? legacyPosition
        return position > read.position || (position == read.position && message.metadata.id.uuidString > read.messageId.uuidString)
    }
}
