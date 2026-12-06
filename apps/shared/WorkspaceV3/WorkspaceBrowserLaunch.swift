// Выбирает способ открытия страницы через состояние рабочего пространства.

import Foundation

@MainActor
extension WorkspaceStore {
    /// One entry point for a website launch; credentials can only come from the PKCE exchange.
    /// Обрабатывает данные для `handleBrowserLaunch` с учётом `url`.
    func handleBrowserLaunch(_ url: URL) {
        openAuthenticationURL(url)
    }
}
