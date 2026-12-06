// Собирает параметры создания запуска в общий формат команды.

import Foundation
import OriDomain

public struct CreateRun: Codable, Equatable, Sendable {
    public let projectId: UUID
    public let goal: String
    // Создаёт `CreateRun` с указанными значениями `projectId`, `goal`.
    public init(projectId: UUID, goal: String) {
        self.projectId = projectId
        self.goal = goal
    }
}
