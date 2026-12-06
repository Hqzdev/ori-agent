// Передаёт серверу исходные данные для создания проекта.

import Foundation
import OriDomain

public struct CreateProject: Codable, Equatable, Sendable {
    public let name: String
    public let repositoryPath: String
    // Создаёт `CreateProject` с указанными значениями `name`, `repositoryPath`.
    public init(name: String, repositoryPath: String) {
        self.name = name
        self.repositoryPath = repositoryPath
    }
}
