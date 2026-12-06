// Обновляет поисковый индекс сообщений при записи или удалении их текста.

import Foundation

final class WorkspaceRecordIndex {
    private let database: SQLiteDatabase
    // Создаёт `WorkspaceRecordIndex` с переданными зависимостями для выполнения его операций.
    init(database: SQLiteDatabase) { self.database = database }

    // Обновляет данные для `update` с учётом `kind`.
    func update(kind: String, id: UUID, workspaceID: UUID, content: String?) throws {
        guard kind == "Message" else { return }
        // Сначала убираем старый поисковый текст. При отсутствии нового содержимого запись должна исчезнуть из поиска.
        try database.execute("DELETE FROM message_search WHERE record_id = ?", [.text(id.uuidString)])
        if let content {
            try database.execute("INSERT INTO message_search(record_id, workspace_id, content) VALUES (?, ?, ?)",
                [.text(id.uuidString), .text(workspaceID.uuidString), .text(content)])
        }
    }
}
