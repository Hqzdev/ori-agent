// Группирует объекты рабочего пространства для навигации в библиотеке.

import OriDesign
import AppKit
import Observation

nonisolated struct LibraryImage: Codable, Identifiable, Sendable {
    let id: UUID
    let name: String
    let bookmark: Data

    // Загружает изображение.
    func load() throws -> NSImage {
        guard let image = NSImage(data: try previewData()) else { throw CocoaError(.fileReadCorruptFile) }
        return image
    }

    // Готовит предварительный просмотр данные.
    nonisolated func previewData() throws -> Data {
        var stale = false
        let url = try URL(resolvingBookmarkData: bookmark, options: [.withSecurityScope, .withoutUI],
                          bookmarkDataIsStale: &stale)
        return try LocalPreviewReader.read(url)
    }
}

nonisolated struct SavedSite: Codable, Identifiable, Sendable {
    let id: UUID
    var name: String
    var url: URL
}

nonisolated struct AssistantProfile: Codable, Identifiable, Sendable {
    let id: UUID
    var name: String
    var instructions: String
}

@Observable
final class WorkspaceLibrary {
    nonisolated private struct Library: Codable, Sendable {
        var images: [LibraryImage] = []
        var sites: [SavedSite] = []
        var assistants: [AssistantProfile] = []
        var profileDetails: ProfileDetails?
        var featuredSiteIDs: Set<UUID>?
    }

    private var library = Library()
    private var account: String?
    private var revision = 0
    private let defaults: UserDefaults
    var images: [LibraryImage] { library.images }
    var sites: [SavedSite] { library.sites }
    var assistants: [AssistantProfile] { library.assistants }
    var profileDetails: ProfileDetails? { library.profileDetails }
    var featuredSiteIDs: Set<UUID> { library.featuredSiteIDs ?? [] }

    // Создаёт `WorkspaceLibrary` из `defaults`.
    init(defaults: UserDefaults = .standard) { self.defaults = defaults }

    // Выбирает аккаунт.
    func selectAccount(_ email: String?) {
        revision += 1
        let email = email?.lowercased()
        guard account != email else { return }
        account = email
        library = email.flatMap { defaults.data(forKey: key($0)) }
            .flatMap { try? JSONDecoder().decode(Library.self, from: $0) } ?? Library()
    }

    // Восстанавливает аккаунт.
    func restoreAccount(_ email: String?) async {
        let email = email?.lowercased()
        guard account != email else { return }
        revision += 1
        let version = revision
        let data = email.flatMap { defaults.data(forKey: key($0)) }
        let restored = await Task.detached(priority: .userInitiated) { Self.decode(data) }.value
        guard !Task.isCancelled, revision == version else { return }
        account = email
        library = restored
    }

    // Читает данные JSON и преобразует их в ожидаемый тип.
    nonisolated private static func decode(_ data: Data?) -> Library {
        data.flatMap { try? JSONDecoder().decode(Library.self, from: $0) } ?? Library()
    }

    // Импортирует изображения.
    func importImages(_ urls: [URL]) throws {
        var imported: [LibraryImage] = []
        for url in urls {
            let scoped = url.startAccessingSecurityScopedResource()
            defer { if scoped { url.stopAccessingSecurityScopedResource() } }
            guard NSImage(contentsOf: url) != nil else { throw CocoaError(.fileReadCorruptFile) }
            let bookmark = try url.bookmarkData(options: .withSecurityScope, includingResourceValuesForKeys: nil,
                                                relativeTo: nil)
            imported.append(LibraryImage(id: UUID(), name: url.lastPathComponent, bookmark: bookmark))
        }
        library.images.insert(contentsOf: imported, at: 0)
        persist()
    }

    // Сохраняет данные для `saveSite` с учётом `site`.
    func saveSite(_ site: SavedSite) { library.sites.insert(site, at: 0); persist() }
    // Сохраняет данные для `saveAssistant` с учётом `assistant`.
    func saveAssistant(_ assistant: AssistantProfile) {
        if let index = library.assistants.firstIndex(where: { $0.id == assistant.id }) {
            library.assistants[index] = assistant
        } else { library.assistants.insert(assistant, at: 0) }
        persist()
    }
    // Удаляет изображение по переданному идентификатору.
    func removeImage(_ id: UUID) { library.images.removeAll { $0.id == id }; persist() }
    // Удаляет данные для `removeSite` с учётом `id`.
    func removeSite(_ id: UUID) {
        library.sites.removeAll { $0.id == id }
        library.featuredSiteIDs?.remove(id)
        persist()
    }
    // Удаляет данные для `removeAssistant` с учётом `id`.
    func removeAssistant(_ id: UUID) { library.assistants.removeAll { $0.id == id }; persist() }
    // Сохраняет профиль.
    func saveProfile(_ details: ProfileDetails) {
        guard details.isValid else { return }
        library.profileDetails = details
        persist()
    }
    // Обрабатывает `featureSites` с данными `ids`.
    func featureSites(_ ids: Set<UUID>) {
        library.featuredSiteIDs = ids.intersection(Set(library.sites.map(\.id)))
        persist()
    }
    // Возвращает ключ по `account`.
    private func key(_ account: String) -> String { "blot.workspace.library." + account }
    // Сохраняет результат операции `persist`.
    private func persist() {
        guard let account, let data = try? JSONEncoder().encode(library) else { return }
        defaults.set(data, forKey: key(account))
    }
}
