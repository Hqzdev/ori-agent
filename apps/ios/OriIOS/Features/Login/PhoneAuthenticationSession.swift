// Ведёт состояние входа на iPhone во время перехода в браузер и обратно.

import Foundation

struct PhoneAuthenticationSession: Identifiable {
    let id = UUID()
    var route: WorkspaceRoute
}
