// Объясняет пользователю режим выполнения расписания на устройстве.

import OriDomain
import SwiftUI

struct WorkspaceSchedulePolicyLabel: View {
    let policy: OriV3.MissedRunPolicy
    @Environment(WorkspaceStore.self) private var store
    var body: some View { Text(title) }
    private var title: String {
        Self.title(policy, russian: store.language == "ru")
    }
    // Подбирает заголовок для отображения с учётом `policy`.
    static func title(_ policy: OriV3.MissedRunPolicy, russian: Bool) -> String {
        switch policy {
        case .coalesce: return russian ? "Один запуск за всё пропущенное" : "One combined missed run"
        case .catch_up: return russian ? "Догнать пропущенные запуски" : "Catch up missed runs"
        case .skip: return russian ? "Пропустить опоздавшие запуски" : "Skip missed runs"
        }
    }
}
