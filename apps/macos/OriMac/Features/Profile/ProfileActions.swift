// Собирает действия, доступные из пользовательского профиля.

import OriDesign
import SwiftUI

enum ProfileMenuAction {
    case profile, usage, pet, invitation, settings, shortcuts, guide, about, logOut
}

enum ProfileSheet: String, Identifiable {
    case invitation, guide, about
    var id: String { rawValue }
}

extension AppState {
    // Открывает работу `AppState`.
    func openPet() {
        openSection(.ori)
    }

    // Открывает данные для `openProfileSettings` с учётом `section`.
    func openProfileSettings(_ section: SettingsSection) {
        profileVisible = false
        settings.section = section
        showingSettings = true
    }
}
