// Связывает список интеграций в оболочке Mac с данными аккаунта.

import OriDesign
import Foundation

struct AccountPlugin: Codable, Equatable, Identifiable {
    let id: String
    let name: String
    let icon: String
    let launchURL: URL
    var usageCount: Int = 0
}

/// Installation membership comes from the signed-in account, never the usage cache.
final class AccountPluginUsage {
    private let defaults: UserDefaults

    // Создаёт `AccountPluginUsage` из `defaults`.
    init(defaults: UserDefaults = .standard) { self.defaults = defaults }

    // Определяет результат `mostUsed` по `user`.
    func mostUsed(for user: AuthUser?) -> [AccountPlugin] {
        guard let user else { return [] }
        let counts = counts(for: user.email)
        return user.installedPlugins.sorted { lhs, rhs in
            let left = lhs.usageCount + (counts[lhs.id] ?? 0)
            let right = rhs.usageCount + (counts[rhs.id] ?? 0)
            if left != right { return left > right }
            return lhs.name.localizedStandardCompare(rhs.name) == .orderedAscending
        }
    }

    // Записывает данные для `recordOpening` с учётом `pluginID`.
    func recordOpening(_ pluginID: String, for user: AuthUser) {
        guard user.installedPlugins.contains(where: { $0.id == pluginID }) else { return }
        var counts = counts(for: user.email)
        counts[pluginID, default: 0] += 1
        defaults.set(counts, forKey: key(for: user.email))
    }

    // Определяет результат `counts` по `account`.
    private func counts(for account: String) -> [String: Int] {
        defaults.dictionary(forKey: key(for: account)) as? [String: Int] ?? [:]
    }

    // Возвращает ключ по `account`.
    private func key(for account: String) -> String { "blot.plugins.usage." + account.lowercased() }
}
