// Описывает команду добавления новой версии требований в проект.

import Foundation
import OriDomain

public struct AddSpecificationRevision: Codable, Equatable, Sendable {
    public let runId: UUID
    public let content: String
    // Создаёт `AddSpecificationRevision` с указанными значениями `runId`, `content`.
    public init(runId: UUID, content: String) {
        self.runId = runId
        self.content = content
    }
}
