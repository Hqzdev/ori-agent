// Представляет ошибки локального API в форме, пригодной для обработки клиентом.

import Foundation

public struct APIError: Codable, Equatable, Sendable {
    public let code: String
    public let message: String
    public let details: [String: String]
    // Создаёт `APIError` с указанными значениями `code`, `message`, `details`.
    public init(code: String, message: String, details: [String: String] = [:]) {
        self.code = code
        self.message = message
        self.details = details
    }
}
