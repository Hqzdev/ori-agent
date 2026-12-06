// Собирает данные новой задачи для отправки в локальный API.

import Foundation
import OriDomain

public struct CreateTask: Codable, Equatable, Sendable {
    public let projectId: UUID
    public let runId: UUID
    public let title: String
    public let acceptanceCriteria: [String]
    public let dependencyIds: Set<UUID>
    // Собирает исходные данные для `CreateTask`, включая `projectId`, `runId`, `title`.
    public init(projectId: UUID, runId: UUID, title: String, acceptanceCriteria: [String], dependencyIds: Set<UUID>) {
        self.projectId = projectId
        self.runId = runId
        self.title = title
        self.acceptanceCriteria = acceptanceCriteria
        self.dependencyIds = dependencyIds
    }
}
