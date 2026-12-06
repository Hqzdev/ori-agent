// Даёт расписаниям общий источник времени для выполнения и проверок.

import Foundation

public protocol WorkspaceScheduleClock: Sendable {
    // Возвращает время, установленное для проверки сценария.
    func now() async -> Date
    // Обрабатывает `sleep` с данными `date`.
    func sleep(until date: Date) async throws
}

public struct WorkspaceSystemScheduleClock: WorkspaceScheduleClock {
    // Создаёт `WorkspaceSystemScheduleClock` с исходными настройками.
    public init() {}
    // Возвращает время, установленное для проверки сценария.
    public func now() async -> Date { Date() }
    // Обрабатывает `sleep` с данными `date`.
    public func sleep(until date: Date) async throws {
        try await _Concurrency.Task.sleep(for: .seconds(max(0, date.timeIntervalSinceNow)))
    }
}
