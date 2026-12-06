// Хранит несохранённый состав и настройки группы, пока пользователь редактирует её.

import Foundation

/// Editing is local until Save; selection order also supplies a deterministic coordinator fallback.
struct WorkspaceGroupDraft {
    var title: String
    let creationCommandID = UUID()
    let expectedVersion: Int?
    private(set) var selectedIDs: [UUID]
    private(set) var coordinatorID: UUID?

    // Собирает исходные данные для `WorkspaceGroupDraft`, включая `title`, `selectedIDs`,
    // `coordinatorID`.
    init(title: String = "", selectedIDs: [UUID] = [], coordinatorID: UUID? = nil, expectedVersion: Int? = nil) {
        self.title = title
        self.expectedVersion = expectedVersion
        var seen: Set<UUID> = []
        let unique = selectedIDs.filter { seen.insert($0).inserted }
        self.selectedIDs = unique
        self.coordinatorID = coordinatorID.flatMap { unique.contains($0) ? $0 : nil } ?? unique.first
    }

    var canSave: Bool { !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && !selectedIDs.isEmpty }
    var orderedAgentIDs: [UUID] {
        guard let coordinatorID else { return [] }
        return [coordinatorID] + selectedIDs.filter { $0 != coordinatorID }
    }

    // Переключает черновик.
    mutating func toggle(_ id: UUID) {
        if selectedIDs.contains(id) { remove(id) }
        else { selectedIDs.append(id); if coordinatorID == nil { coordinatorID = id } }
    }
    // Удаляет черновик по `id`.
    mutating func remove(_ id: UUID) {
        selectedIDs.removeAll { $0 == id }
        if coordinatorID == id { coordinatorID = selectedIDs.first }
    }
    // Выбирает данные для `selectAll` с учётом `ids`.
    mutating func selectAll(_ ids: [UUID]) {
        for id in ids where !selectedIDs.contains(id) { selectedIDs.append(id) }
        if coordinatorID == nil { coordinatorID = selectedIDs.first }
    }
    // Очищает черновик.
    mutating func clear() { selectedIDs = []; coordinatorID = nil }
    // Обрабатывает `coordinate` с данными `id`.
    mutating func coordinate(with id: UUID) { if selectedIDs.contains(id) { coordinatorID = id } }
    // Сверяет черновик.
    mutating func reconcile(availableIDs: Set<UUID>) {
        for id in selectedIDs where !availableIDs.contains(id) { remove(id) }
    }
}
