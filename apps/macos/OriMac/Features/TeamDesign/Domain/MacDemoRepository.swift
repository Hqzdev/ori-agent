// Хранит данные сценария, которые читает и меняет демонстрационный интерфейс.

import Foundation

protocol MacDemoRepository {
    // Загружает хранилище.
    func load() throws -> MacDemoState?
    // Сохраняет состояние.
    func save(_ state: MacDemoState) throws
}

struct MacDemoFileRepository: MacDemoRepository {
    let url: URL

    // Возвращает результат `applicationRepository` для текущего состояния `MacDemoFileRepository`.
    static func applicationRepository() -> Self {
        let directory = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("Blot/Demo", isDirectory: true)
        return Self(url: directory.appendingPathComponent("workspace-v1.json"))
    }

    // Загружает хранилище.
    func load() throws -> MacDemoState? {
        guard FileManager.default.fileExists(atPath: url.path) else { return nil }
        let state = try JSONDecoder().decode(MacDemoState.self, from: Data(contentsOf: url))
        guard state.version == 1, !state.agents.isEmpty else {
            throw CocoaError(.fileReadCorruptFile)
        }
        return state
    }

    // Сохраняет состояние.
    func save(_ state: MacDemoState) throws {
        try FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.sortedKeys]
        try encoder.encode(state).write(to: url, options: .atomic)
    }
}
