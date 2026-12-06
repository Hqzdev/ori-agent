// Координирует доступ к исполнителям, пока в пространстве выполняются задачи.

import Foundation

/// Shared by all chat and task runtimes in one installation. Waiting is cancellable.
public actor WorkspaceExecutorPool {
    private var active = 0
    private let limit: Int
    // Создаёт `WorkspaceExecutorPool` из `limit`.
    public init(limit: Int = 4) { self.limit = min(4, max(1, limit)) }
    // Выполняет действие `acquire` в `WorkspaceExecutorPool`.
    public func acquire() async throws {
        while active >= limit {
            try _Concurrency.Task.checkCancellation()
            try await _Concurrency.Task.sleep(for: .milliseconds(25))
        }
        try _Concurrency.Task.checkCancellation()
        active += 1
    }
    // Освобождает результат операции `release`.
    public func release() { precondition(active > 0); active -= 1 }
}
