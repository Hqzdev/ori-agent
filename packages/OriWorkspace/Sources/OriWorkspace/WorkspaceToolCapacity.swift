// Проверяет лимит назначаемых инструментов при настройке агента. Встроенные операции не занимают пользовательские слоты.

import Foundation

/// Built-in browser and session files do not consume the user's 100 assigned-tool slots.
enum WorkspaceToolCapacity {
    // Проверяет условие `accepts` для `tools`.
    static func accepts(_ tools: Set<String>) -> Bool {
        tools.subtracting(WorkspaceBrowserCatalog.toolIDs).subtracting(WorkspaceSessionFileCatalog.toolIDs).subtracting(["file_read", "document_create"]).count <= 100
    }
}
