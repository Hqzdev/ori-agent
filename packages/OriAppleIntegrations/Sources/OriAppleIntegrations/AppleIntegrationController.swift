// Координирует системные возможности и разрешения, которые использует рабочее пространство.

import OriDomain
import OriWorkspace
import Foundation
import Observation
#if os(iOS)
import MessageUI
#endif

@MainActor
public protocol AppleIntegrationExecuting: Sendable {
    var interactions: AppleInteractionCenter { get }
    // Определяет результат `resources` по `plugin`, `selected`.
    func resources(_ plugin: ApplePluginID, selected: [String]) async throws -> [AppleResource]
    // Проверяет условие `accessible` для `plugin`.
    func accessible(_ plugin: ApplePluginID, resources: [String]) async -> Bool
    // Выполняет инструмент.
    func execute(_ tool: AppleTool, arguments: ChatJSON) async throws -> ChatJSON
    // Обрабатывает `reviseMailDraft` с данными `arguments`, `draft`.
    func reviseMailDraft(arguments: ChatJSON, draft: WorkspaceCardContent.MailDraft) async throws
    // Обрабатывает `discardMailDraft` с данными `arguments`.
    func discardMailDraft(arguments: ChatJSON) async throws
    // Готовит предварительный просмотр инструмент.
    func preview(_ tool: AppleTool, arguments: ChatJSON) async throws -> ChatJSON?
}

public extension AppleIntegrationExecuting {
    // Обрабатывает `reviseMailDraft` с данными `arguments`, `draft`.
    func reviseMailDraft(arguments: ChatJSON, draft: WorkspaceCardContent.MailDraft) async throws { throw AppleIntegrationError.unavailable }
    // Обрабатывает `discardMailDraft` с данными `arguments`.
    func discardMailDraft(arguments: ChatJSON) async throws { throw AppleIntegrationError.unavailable }
}

@MainActor @Observable
public final class AppleIntegrationController: AppleIntegrationExecuting {
    public let interactions = AppleInteractionCenter()
    public private(set) var revision = 0
    private let events = AppleEventStore()
    private let contacts = AppleContactStore()
    private let folders: AppleFolderStore
    private let shortcuts: AppleShortcutStore
    #if os(macOS)
    private let automation = AppleAutomation()
    #endif
    // Создаёт `AppleIntegrationController` из `bookmarkFile`.
    public init(bookmarkFile: URL) throws {
        folders = try AppleFolderStore(file: bookmarkFile)
        shortcuts = try AppleShortcutStore(file: bookmarkFile.deletingLastPathComponent().appendingPathComponent("AppleShortcuts.plist"))
    }
    // Проверяет данные для `verifyShortcut` с учётом `name`.
    public func verifyShortcut(_ name: String) async throws {
        guard !name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, name.utf8.count <= 500 else { throw AppleIntegrationError.invalidArguments }
        try shortcuts.invalidate(name); revision += 1
        _ = try await interactions.runShortcut(name: name, input: "")
        try shortcuts.verified(name)
        revision += 1
    }
    // Отбирает подходящие элементы для `resources`.
    public func resources(_ plugin: ApplePluginID, selected: [String]) async throws -> [AppleResource] {
        let available: [AppleResource]
        switch plugin {
        case .calendar, .reminders: available = events.resources(plugin)
        case .contacts: available = [.init(id: "contacts", name: contacts.limited ? "Выбранные контакты" : "Доступные контакты")]
        case .files: available = folders.resources
        case .shortcuts: available = shortcuts.resources
        case .mail, .notes:
            #if os(macOS)
            available = try await automation.resources(plugin)
            #else
            available = plugin == .mail ? [.init(id: "compose", name: "Системный редактор письма")] : []
            #endif
        }
        return available.filter { selected.contains($0.id) }
    }
    // Запрашивает данные для `requestResources` с учётом `plugin`.
    public func requestResources(_ plugin: ApplePluginID) async throws -> [AppleResource] {
        guard plugin.available else { throw AppleIntegrationError.unavailable }
        switch plugin {
        case .calendar, .reminders: try await events.authorize(plugin); return events.resources(plugin)
        case .contacts: try await contacts.authorize(); return [.init(id: "contacts", name: contacts.limited ? "Выбранные контакты" : "Доступные контакты")]
        case .files: return folders.resources
        case .shortcuts: return shortcuts.resources
        case .mail, .notes:
            #if os(macOS)
            try automation.requireRunning(plugin)
            guard await automation.authorized(plugin, request: true) else { throw AppleIntegrationError.permissionDenied }
            return try await automation.resources(plugin)
            #else
            guard plugin == .mail, MFMailComposeViewController.canSendMail() else { throw AppleIntegrationError.unavailable }
            return [.init(id: "compose", name: "Системный редактор письма")]
            #endif
        }
    }
    // Добавляет данные для `addFolder` с учётом `url`.
    public func addFolder(_ url: URL) throws -> AppleResource { let resource = try folders.add(url); revision += 1; return resource }
    // Возвращает статус по `plugin`.
    public func status(_ plugin: ApplePluginID, resources: [String]) async -> String {
        guard plugin.available else { return "Доступно на Mac" }
        guard !resources.isEmpty else { return "Нужна настройка" }
        let authorized: Bool
        switch plugin {
        case .calendar, .reminders:
            authorized = events.authorized(plugin) && Set(resources).isSubset(of: Set(events.resources(plugin).map(\.id)))
        case .contacts:
            if contacts.limited { return "Доступ ограничен" }
            authorized = contacts.authorized
        case .files: authorized = folders.accessible(resources)
        case .shortcuts:
            #if os(macOS)
            if !automation.isRunning(plugin) { return "Приложение закрыто" }
            #endif
            return shortcuts.contains(resources) ? "Подключено" : "Нужна настройка"
        case .mail, .notes:
            #if os(macOS)
            if !automation.isRunning(plugin) { return "Приложение закрыто" }
            authorized = await automation.authorized(plugin)
            #else
            authorized = plugin == .mail && MFMailComposeViewController.canSendMail()
            #endif
        }
        return authorized ? "Подключено" : "Нужно разрешение"
    }
    // Проверяет условие `accessible` для `plugin`.
    public func accessible(_ plugin: ApplePluginID, resources: [String]) async -> Bool {
        let value = await status(plugin, resources: resources)
        return value == "Подключено" || value == "Доступ ограничен"
    }
    // Выполняет инструмент.
    public func execute(_ tool: AppleTool, arguments json: ChatJSON) async throws -> ChatJSON {
        let arguments = try AppleArguments(json)
        return try await executeArguments(tool, arguments: arguments)
    }
    // Выполняет аргументы.
    private func executeArguments(_ tool: AppleTool, arguments: AppleArguments) async throws -> ChatJSON {
        switch tool.plugin {
        case .calendar, .reminders: return try await events.execute(tool, arguments: arguments)
        case .contacts: return try contacts.execute(tool, arguments: arguments)
        case .files: return try folders.execute(tool, arguments: arguments)
        case .shortcuts:
            let name = try arguments.required("resource_id")
            do { return try await interactions.runShortcut(name: name, input: arguments["input"] ?? "") }
            catch { try? shortcuts.invalidate(name); revision += 1; throw error }
        case .mail, .notes:
            #if os(macOS)
            return try await automation.execute(tool, arguments: arguments)
            #else
            return try await interactions.compose(arguments)
            #endif
        }
    }
    // Обрабатывает `reviseMailDraft` с данными `arguments`, `draft`.
    public func reviseMailDraft(arguments: ChatJSON, draft: WorkspaceCardContent.MailDraft) async throws {
        #if os(macOS)
        guard case .object(var fields) = arguments else { throw AppleIntegrationError.invalidArguments }
        fields["recipient"] = .string(draft.recipient); fields["subject"] = .string(draft.subject); fields["body"] = .string(draft.body)
        _ = try await automation.mailDraft(operation: "update_draft", arguments: AppleArguments(.object(fields)))
        #else
        throw AppleIntegrationError.unavailable
        #endif
    }
    // Обрабатывает `discardMailDraft` с данными `arguments`.
    public func discardMailDraft(arguments: ChatJSON) async throws {
        #if os(macOS)
        _ = try await automation.mailDraft(operation: "discard_draft", arguments: AppleArguments(arguments))
        #else
        throw AppleIntegrationError.unavailable
        #endif
    }
    // Готовит предварительный просмотр инструмент.
    public func preview(_ tool: AppleTool, arguments json: ChatJSON) async throws -> ChatJSON? {
        let arguments = try AppleArguments(json)
        guard tool.needsConfirmation else { return nil }
        switch tool.plugin {
        case .calendar, .reminders: return try events.preview(tool, arguments: arguments)
        case .contacts: return try contacts.preview(arguments)
        case .files: return try folders.preview(arguments)
        case .mail, .notes:
            #if os(macOS)
            return try await automation.execute(tool, arguments: arguments, preview: true)
            #else
            return nil
            #endif
        case .shortcuts: return nil
        }
    }

    // Выполняет действие `changed` в `AppleIntegrationController`.
    public func changed() { revision += 1 }
}
