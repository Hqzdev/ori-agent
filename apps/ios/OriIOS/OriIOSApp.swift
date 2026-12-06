// Создаёт корневой интерфейс и обрабатывает входные события приложения iPhone.

import OriDesign
import SwiftUI

@main
struct OriIOSApp: App {
    @State private var workspace = WorkspaceBootstrap.makeStore()
    // Создаёт `OriIOSApp` и подготавливает его начальное состояние.
    init() { OriIconAppearance.configureNavigation() }
    var body: some Scene {
        WindowGroup { WorkspaceRootView(store: workspace) }
    }
}
