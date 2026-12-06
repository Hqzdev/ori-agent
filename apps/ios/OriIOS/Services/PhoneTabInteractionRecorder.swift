// Записывает события взаимодействия с вкладками для проверки навигации.

#if DEBUG
import Foundation
/// Records UI-test input and feedback requests without changing accessibility labels.
@MainActor
final class PhoneTabInteractionRecorder {
    private struct Event: Codable {
        let route: String
        let sequence: Int
    }
    private struct Snapshot: Codable {
        var taps: [Event] = []
        var feedback: [Event] = []
    }

    private let url: URL
    private var snapshot = Snapshot()

    // Создаёт `PhoneTabInteractionRecorder` и подготавливает его начальное состояние.
    init?() {
        guard ProcessInfo.processInfo.arguments.contains("--tab-interaction-probe"),
              let directory = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first else { return nil }
        url = directory.appendingPathComponent("tab-interactions.json")
        save()
    }

    // Обрабатывает `tapped` с данными `route`, `sequence`.
    func tapped(_ route: WorkspaceRoute, sequence: Int) {
        snapshot.taps.append(Event(route: route.rawValue, sequence: sequence))
        save()
    }

    // Обрабатывает `requestedFeedback` с данными `route`, `sequence`.
    func requestedFeedback(_ route: WorkspaceRoute, sequence: Int) {
        snapshot.feedback.append(Event(route: route.rawValue, sequence: sequence))
        save()
    }

    // Сохраняет результат операции `save`.
    private func save() {
        guard let data = try? JSONEncoder().encode(snapshot) else { return }
        try? data.write(to: url, options: .atomic)
    }
}
#endif
