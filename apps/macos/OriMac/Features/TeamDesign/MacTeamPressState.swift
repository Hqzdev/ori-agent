// Хранит промежуточное состояние нажатия для различения действий указателем.

import SwiftUI

/// Read at activation time because a native button can queue its action before
/// SwiftUI has updated the enabled state after a hold.
@MainActor final class MacTeamPressState {
    private var menuOpen = false

    // Начинает меню.
    func beginMenu() { menuOpen = true }
    // Завершает меню.
    func endMenu() { menuOpen = false }

    // Активирует действие.
    func activate(_ action: () -> Void) {
        guard !menuOpen else { return }
        action()
    }
}

extension EnvironmentValues {
    @Entry var macTeamPressState: MacTeamPressState? = nil
}
