// Управляет входом на сайты в браузере рабочего пространства.

import OriDesign
import Observation

@MainActor @Observable
final class WorkspaceBrowserSignIn {
    private(set) var isActive = false
    @ObservationIgnored private var task: _Concurrency.Task<Void, Never>?

    // Запускает данные для `start` с учётом `operation`.
    func start(_ operation: @escaping @MainActor () async -> Void) {
        guard !isActive else { return }
        isActive = true
        task = _Concurrency.Task {
            defer { isActive = false; task = nil }
            #if os(iOS)
            // Let the split finish before the system browser covers the welcome screen.
            do { try await _Concurrency.Task.sleep(for: .seconds(OriInterfaceMotion.Duration.standard)) }
            catch { return }
            #endif
            guard !_Concurrency.Task.isCancelled else { return }
            await operation()
        }
    }

    // Отменяет работу `WorkspaceBrowserSignIn`.
    func cancel() { task?.cancel() }
}
