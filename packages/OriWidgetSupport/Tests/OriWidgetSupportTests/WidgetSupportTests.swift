// Проверяет снимки и переходы, которыми обмениваются приложение и виджеты.

import OriDomain
import Foundation
import Testing
@testable import OriWidgetSupport

struct WidgetSupportTests {
    private let owner = UUID()
    private let now = Date(timeIntervalSince1970: 1_794_000_000)

    // Проверяет ожидаемое поведение в сценарии `destinationsRoundTripAndRejectUntrustedLinks`.
    @Test func destinationsRoundTripAndRejectUntrustedLinks() throws {
        let id = UUID()
        for destination: WidgetDestination in [.compose, .agents, .schedules, .overview, .agent(id), .conversation(id)] {
            #expect(WidgetDestination(url: destination.url) == destination)
        }
        for raw in ["https://widgets/compose", "blot-agent-macos://widgets/compose", "blot-agent-ios://widgets/unknown",
                    "blot-agent-ios://widgets/chat/not-a-uuid", "blot-agent-ios://widgets/compose?approve=true",
                    "blot-agent-ios://widgets/compose#anything", "blot-agent-ios://user@widgets/compose",
                    "blot-agent-ios://widgets/chat/\(id)/extra", "blot-agent-ios://widgets//compose"] {
            #expect(WidgetDestination(url: try #require(URL(string: raw))) == nil)
        }
    }

    // Проверяет ожидаемое поведение в сценарии `projectionExcludesArchivedAndOtherAccounts`.
    @Test func projectionExcludesArchivedAndOtherAccounts() throws {
        let agent = try makeAgent()
        let active = try makeChat(agent: agent.metadata.id)
        let archived = try makeChat(agent: agent.metadata.id, archived: true)
        let foreign = try makeChat(agent: agent.metadata.id, ownerID: UUID())
        let result = project(agents: [agent], chats: [active, archived, foreign], messages: [
            try makeMessage(chat: active.metadata.id, delivery: .running),
            try makeMessage(chat: archived.metadata.id, delivery: .running),
            try makeMessage(chat: foreign.metadata.id, delivery: .completed),
        ])
        #expect(result.conversations.map(\.id) == [active.metadata.id])
        #expect(result.runningCount == 1)
        #expect(result.completedCount == 0)
        #expect(result.agents.first?.state == .running)
        let data = String(decoding: try JSONEncoder().encode(result), as: UTF8.self)
        #expect(!data.contains("PRIVATE MESSAGE"))
        #expect(!data.contains("PRIVATE INSTRUCTIONS"))
    }

    // Проверяет ожидаемое поведение в сценарии `latestResponseWinsOverOlderRunningMessage`.
    @Test func latestResponseWinsOverOlderRunningMessage() throws {
        let chat = try makeChat()
        let result = project(chats: [chat], messages: [
            try makeMessage(chat: chat.metadata.id, delivery: .running, age: 60),
            try makeMessage(chat: chat.metadata.id, delivery: .completed),
        ])
        #expect(result.conversations.first?.state == .completed)
        #expect(result.runningCount == 0)
        #expect(result.completedCount == 1)
    }

    // Проверяет ожидаемое поведение в сценарии
    // `decisionsExcludeExpiredActionsAndDoNotDuplicateTasks`.
    @Test func decisionsExcludeExpiredActionsAndDoNotDuplicateTasks() throws {
        let chat = try makeChat()
        let task = try makeTask(chat: chat.metadata.id, state: .waiting_user)
        let valid = try makeAction(task: task, expires: now.addingTimeInterval(60))
        let expired = try makeAction(task: task, expires: now.addingTimeInterval(-1))
        let result = project(chats: [chat], tasks: [task], actions: [valid, expired])
        #expect(result.decisions.count == 1)
        #expect(result.decisions.first?.id == valid.metadata.id)
        #expect(result.conversations.first?.state == .waiting)
    }

    // Проверяет ожидаемое поведение в сценарии `taskStateOverridesOldMessageAndWaitingComesFirst`.
    @Test func taskStateOverridesOldMessageAndWaitingComesFirst() throws {
        let chat = try makeChat()
        let runningChat = try makeChat()
        let task = try makeTask(chat: chat.metadata.id, state: .waiting_user)
        let result = project(chats: [runningChat, chat], messages: [
            try makeMessage(chat: chat.metadata.id, delivery: .completed, age: 60),
            try makeMessage(chat: runningChat.metadata.id, delivery: .running),
        ], tasks: [task])
        #expect(result.conversations.first?.id == chat.metadata.id)
        #expect(result.decisions.first?.conversationID == chat.metadata.id)
        #expect(result.runningCount == 1)
    }

    // Проверяет ожидаемое поведение в сценарии `signedOutProjectionContainsNoWorkspaceData`.
    @Test func signedOutProjectionContainsNoWorkspaceData() throws {
        let agent = try makeAgent()
        let result = WidgetSnapshotProjector().project(ownerID: nil, agents: [agent], conversations: [try makeChat()],
            messages: [], tasks: [], actions: [], schedules: [], language: "en", now: now)
        #expect(!result.isSignedIn)
        #expect(result.agents.isEmpty)
        #expect(result.conversations.isEmpty)
        #expect(result.language == "en")
    }

    // Проверяет ожидаемое поведение в сценарии `schedulesAreFutureOnlyAndOrdered`.
    @Test func schedulesAreFutureOnlyAndOrdered() {
        let schedules = [-30.0, 600, 60].map {
            WidgetSchedule(id: UUID(), title: "Schedule", agentID: nil, nextRun: now.addingTimeInterval($0))
        }
        let result = project(schedules: schedules)
        #expect(result.schedules.map(\.nextRun) == [now.addingTimeInterval(60), now.addingTimeInterval(600)])
    }

    // Проверяет ожидаемое поведение в сценарии
    // `storeAtomicallyReplacesAccountDataAndThrottlesUnchangedWrites`.
    @Test func storeAtomicallyReplacesAccountDataAndThrottlesUnchangedWrites() throws {
        let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: directory) }
        let store = WidgetSnapshotStore(directory: directory)
        #expect(try store.read() == nil)
        let signedIn = WidgetSnapshot(ownerID: owner, updatedAt: now)
        #expect(try store.write(signedIn))
        #expect(try !store.write(signedIn))
        var heartbeat = signedIn; heartbeat.updatedAt = now.addingTimeInterval(61)
        #expect(try store.write(heartbeat))
        let signedOut = WidgetSnapshot(updatedAt: now.addingTimeInterval(62))
        #expect(try store.write(signedOut))
        #expect(try store.read() == signedOut)
    }

    // Проверяет ожидаемое поведение в сценарии `corruptOrUnsupportedDataFailsExplicitly`.
    @Test func corruptOrUnsupportedDataFailsExplicitly() throws {
        let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: directory) }
        let store = WidgetSnapshotStore(directory: directory)
        try store.write(WidgetSnapshot())
        let file = directory.appendingPathComponent("WidgetSnapshot.json")
        var json = try #require(JSONSerialization.jsonObject(with: Data(contentsOf: file)) as? [String: Any])
        json["version"] = 99
        try JSONSerialization.data(withJSONObject: json).write(to: file)
        #expect(throws: WidgetSnapshotStore.Failure.self) { try store.read() }
        try Data("invalid json".utf8).write(to: file)
        #expect(throws: (any Error).self) { try store.read() }
        #expect(throws: WidgetSnapshotStore.Failure.self) { try WidgetSnapshotStore(directory: nil).read() }
    }

    // Возвращает проект по `agents`.
    private func project(agents: [OriV3.AgentProfile] = [], chats: [OriV3.Conversation] = [],
                         messages: [OriV3.Message] = [], tasks: [OriV3.Task] = [],
                         actions: [OriV3.PreparedAction] = [], schedules: [WidgetSchedule] = []) -> WidgetSnapshot {
        WidgetSnapshotProjector().project(ownerID: owner, agents: agents, conversations: chats, messages: messages,
            tasks: tasks, actions: actions, schedules: schedules, language: "ru", now: now)
    }
    // Возвращает метаданные по `ownerID`.
    private func metadata(ownerID: UUID? = nil, age: TimeInterval = 0) throws -> OriV3.RecordMetadata {
        try .init(id: UUID(), ownerId: ownerID ?? owner, workspaceId: ownerID ?? owner, version: 1,
                  createdAt: now.addingTimeInterval(-age), updatedAt: now.addingTimeInterval(-age))
    }
    // Формирует агента.
    private func makeAgent() throws -> OriV3.AgentProfile {
        try .init(metadata: metadata(), name: "Researcher", roleId: "custom", avatarShape: "round", avatarColor: "#B49BE8",
                  instructions: "PRIVATE INSTRUCTIONS", modelId: "gigachat", accessMode: .ask_first)
    }
    // Формирует чат.
    private func makeChat(agent: UUID? = nil, archived: Bool = false, ownerID: UUID? = nil) throws -> OriV3.Conversation {
        try .init(metadata: metadata(ownerID: ownerID), agentId: agent, title: "Research", mobileOwned: true, pinned: false, archived: archived)
    }
    // Формирует сообщение.
    private func makeMessage(chat: UUID, delivery: OriV3.DeliveryState, age: TimeInterval = 0) throws -> OriV3.Message {
        try .init(metadata: metadata(age: age), conversationId: chat, role: .user, content: "PRIVATE MESSAGE",
                  delivery: delivery, commandId: UUID(), artifactIds: [])
    }
    // Формирует задачу.
    private func makeTask(chat: UUID, state: OriV3.TaskState) throws -> OriV3.Task {
        let meta = try metadata()
        let context = try OriV3.ExecutionContext(executorDeviceId: UUID(), originDeviceId: UUID(), taskId: meta.id, revision: 1)
        return try .init(metadata: meta, execution: context, conversationId: chat, goal: "Review the draft", state: state, plan: [])
    }
    // Формирует действие.
    private func makeAction(task: OriV3.Task, expires: Date) throws -> OriV3.PreparedAction {
        try .init(metadata: metadata(), execution: task.execution, toolId: "mail", resource: "draft", parameters: "{}",
                  digest: "digest", consequences: "PRIVATE ACTION", expiresAt: expires, state: .waiting_approval)
    }
}
