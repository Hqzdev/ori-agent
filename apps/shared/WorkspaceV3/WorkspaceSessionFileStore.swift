// Передаёт файловые действия из состояния интерфейса в сервис активной сессии.

import Foundation

@MainActor
extension WorkspaceStore {
    var sessionFileService: LocalWorkspaceService? { serviceForBrowser as? LocalWorkspaceService }
}
