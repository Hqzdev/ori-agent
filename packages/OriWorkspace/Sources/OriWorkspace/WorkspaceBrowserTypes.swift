// Определяет данные команд и результатов, которыми обмениваются ядро и браузер.

import Foundation

public enum WorkspaceBrowserError: String, Error, LocalizedError, Sendable {
    case unavailable, invalidURL, denied, stalePage, busy, unsavedChanges, canceled, unknown, timeout, manualSignIn
    public var errorDescription: String? {
        switch self {
        case .invalidURL: "Откройте HTTPS-адрес. HTTP доступен только для localhost."
        case .denied: "Нет доступа к этой вкладке или сайту."
        case .stalePage: "Страница или элемент изменились. Получите новый снимок страницы."
        case .busy: "Лимит живых вкладок достигнут. Закройте вкладку с несохранённой формой или загрузкой."
        case .unsavedChanges: "На странице есть несохранённая форма. Закройте её вручную."
        case .timeout: "Сайт не ответил вовремя. Проверьте страницу перед продолжением."
        case .manualSignIn: "Провайдер запрещает встроенный вход. Требуется действие пользователя."
        case .canceled: "Действие браузера остановлено."
        case .unknown: "Исход действия неизвестен. Проверьте страницу; автоматического повтора нет."
        case .unavailable: "Встроенный браузер недоступен."
        }
    }
}

public enum WorkspaceBrowserURL {
    /// Address-bar input only. Agent navigation continues to require an explicit, validated URL.
    /// Формирует переход между экранами из `input`.
    public static func userNavigation(_ input: String) throws -> URL {
        let text = input.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty, text.utf8.count <= 8192 else { throw WorkspaceBrowserError.invalidURL }
        if text.contains("://") { return try validated(text) }
        let host = text.components(separatedBy: "/").first ?? text
        let local = host == "localhost" || host.hasPrefix("localhost:") || host.hasPrefix("127.0.0.1") || host.hasPrefix("[::1]")
        if text.rangeOfCharacter(from: .whitespacesAndNewlines) == nil, local || host.contains(".") {
            return try validated((local ? "http://" : "https://") + text)
        }
        guard text.range(of: "^[A-Za-z][A-Za-z0-9+.-]*:", options: .regularExpression) == nil else { throw WorkspaceBrowserError.invalidURL }
        var search = URLComponents(string: "https://www.google.com/search")!
        search.queryItems = [.init(name: "q", value: text)]
        guard let url = search.url else { throw WorkspaceBrowserError.invalidURL }
        return try validated(url.absoluteString)
    }
    // Проверяет входные данные по `text` и отклоняет неподходящие значения.
    public static func validated(_ text: String) throws -> URL {
        guard text.utf8.count <= 8192, let parts = URLComponents(string: text), let scheme = parts.scheme?.lowercased(),
              let host = parts.host?.lowercased(), !host.isEmpty, parts.user == nil, parts.password == nil,
              scheme == "https" || (scheme == "http" && ["localhost", "127.0.0.1", "::1"].contains(host)), let url = parts.url else { throw WorkspaceBrowserError.invalidURL }
        return url
    }
    // Определяет результат `origin` по `url`.
    public static func origin(_ url: URL) throws -> String {
        let valid = try validated(url.absoluteString)
        guard var parts = URLComponents(url: valid, resolvingAgainstBaseURL: false) else { throw WorkspaceBrowserError.invalidURL }
        parts.scheme = parts.scheme?.lowercased(); parts.host = parts.host?.lowercased()
        parts.path = ""; parts.query = nil; parts.fragment = nil
        if parts.port == (parts.scheme == "https" ? 443 : 80) { parts.port = nil }
        guard let origin = parts.string else { throw WorkspaceBrowserError.invalidURL }; return origin
    }
    // Проверяет условие `isRestrictedAuthentication` для `url`.
    public static func isRestrictedAuthentication(_ url: URL) -> Bool {
        let host = url.host?.lowercased() ?? ""
        return host == "accounts.google.com" && (url.path.contains("oauth") || url.path.contains("signin"))
    }
    // Определяет результат `restorable` по `url`.
    public static func restorable(_ url: URL) -> URL? {
        guard var parts = URLComponents(url: url, resolvingAgainstBaseURL: false), (try? validated(url.absoluteString)) != nil else { return nil }
        // Authorization callbacks must not be written to local tab history.
        parts.query = nil; parts.fragment = nil
        return parts.url
    }
}

public struct WorkspaceBrowserScope: Codable, Hashable, Sendable {
    public let sourceID: UUID
    public let taskID: UUID?
    public let agentID: UUID
    // Создаёт `WorkspaceBrowserScope` с указанными значениями `sourceID`, `taskID`, `agentID`.
    public init(sourceID: UUID, taskID: UUID?, agentID: UUID) { self.sourceID = sourceID; self.taskID = taskID; self.agentID = agentID }
}
public enum WorkspaceBrowserSessionKey: Codable, Hashable, Sendable {
    case workspace, agent(UUID), group(UUID)
}

public struct WorkspaceBrowserCommand: Sendable {
    public let id: UUID
    public let name: String
    public let arguments: ChatJSON
    public let scope: WorkspaceBrowserScope
    public let origins: Set<String>
    public let sessionKey: WorkspaceBrowserSessionKey
    // Собирает исходные данные для `WorkspaceBrowserCommand`, включая `id`, `name`, `arguments`.
    public init(id: UUID, name: String, arguments: ChatJSON, scope: WorkspaceBrowserScope, origins: Set<String>, sessionKey: WorkspaceBrowserSessionKey = .workspace) {
        self.id = id; self.name = name; self.arguments = arguments; self.scope = scope; self.origins = origins; self.sessionKey = sessionKey
    }
}
public struct WorkspaceBrowserBinding: Codable, Equatable, Sendable {
    public let tabID: UUID
    public let documentID: UUID
    public let url: String
    public let target: String
    public let interactionRevision: Int
    // Собирает исходные данные для `WorkspaceBrowserBinding`, включая `tabID`, `documentID`, `url`.
    public init(tabID: UUID, documentID: UUID, url: String, target: String = "", interactionRevision: Int = 0) {
        self.tabID = tabID; self.documentID = documentID; self.url = url; self.target = target; self.interactionRevision = interactionRevision
    }
}
public enum WorkspaceBrowserResult: Sendable {
    case value(ChatJSON)
    case image(Data)
}
public struct WorkspaceBrowserProfileInfo: Codable, Equatable, Sendable, Identifiable {
    public let id: UUID
    public let name: String
    // Создаёт `WorkspaceBrowserProfileInfo` с указанными значениями `id`, `name`.
    public init(id: UUID, name: String) { self.id = id; self.name = name }
}
public protocol WorkspaceBrowserExecuting: Sendable {
    // Подготавливает команду в текущем контексте.
    func prepare(_ command: WorkspaceBrowserCommand) async throws -> WorkspaceBrowserBinding
    // Выполняет команду в текущем контексте.
    func execute(_ command: WorkspaceBrowserCommand, binding: WorkspaceBrowserBinding) async throws -> WorkspaceBrowserResult
    // Возвращает `browserProfiles` для `WorkspaceBrowserExecuting`.
    func browserProfiles() async -> [WorkspaceBrowserProfileInfo]
    // Копирует данные для `copyCookies` с учётом `transfer`.
    func copyCookies(_ transfer: WorkspaceCardContent.CookieTransfer) async throws -> Int
    // Начинает данные для `beginManual` с учётом `session`.
    func beginManual(session: WorkspaceBrowserSessionKey, tabID: UUID) async throws
    // Завершает данные для `endManual` с учётом `session`.
    func endManual(session: WorkspaceBrowserSessionKey) async
    // Останавливает данные для `stop` с учётом `scope`.
    func stop(scope: WorkspaceBrowserScope?) async
}
public extension WorkspaceBrowserExecuting {
    // Возвращает `browserProfiles` для `WorkspaceBrowserExecuting`.
    func browserProfiles() async -> [WorkspaceBrowserProfileInfo] { [] }
    // Копирует данные для `copyCookies` с учётом `transfer`.
    func copyCookies(_ transfer: WorkspaceCardContent.CookieTransfer) async throws -> Int { throw WorkspaceBrowserError.unavailable }
    // Начинает данные для `beginManual` с учётом `session`.
    func beginManual(session: WorkspaceBrowserSessionKey, tabID: UUID) async throws { throw WorkspaceBrowserError.unavailable }
    // Завершает данные для `endManual` с учётом `session`.
    func endManual(session: WorkspaceBrowserSessionKey) async {}
}
public struct WorkspaceBrowserAccess: Codable, Equatable, Sendable {
    public var agents: Set<UUID>
    public var origins: Set<String>
    // Создаёт `WorkspaceBrowserAccess` с указанными значениями `agents`, `origins`.
    public init(agents: Set<UUID> = [], origins: Set<String> = []) { self.agents = agents; self.origins = origins }
}
