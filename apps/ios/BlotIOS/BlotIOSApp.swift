// Создаёт корневой интерфейс и обрабатывает входные события приложения iPhone.

import BlotDesign
import SwiftUI

@main
struct BlotIOSApp: App {
    @State private var workspace = WorkspaceBootstrap.makeStore()
    init() { BlotIconAppearance.configureNavigation() }
    var body: some Scene {
        WindowGroup { WorkspaceRootView(store: workspace) }
    }
}
