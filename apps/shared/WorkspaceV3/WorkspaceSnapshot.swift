// Передаёт интерфейсу согласованный набор записей рабочего пространства для построения связанных экранов.

import OriDomain
import OriWorkspace
import Foundation

struct WorkspaceSnapshot: Codable, Equatable, Sendable {
    var localConnectedPluginIDs: [String]?
    var cards: [OriV3.ConversationCard]?
    var projects: [OriV3.Project]?
    var pairedDevices: [WorkspacePairedDevice]?
    var messagePins: [WorkspaceMessagePin]?
    var pinnedGroupPlans: [UUID: UUID]?
    var toolInvocations: [OriV3.ToolInvocation]?
    var tasks: [OriV3.Task]?
    var automationRuns: [OriV3.AutomationRun]?
    var scheduleFailures: [UUID]?
    var preparedActions: [OriV3.PreparedAction]?
    var modelSteps: [OriV3.ModelStep]?
    var ownerID: UUID?
    var localDeviceID: UUID?
    var participants: [OriV3.ConversationParticipant]?
    var reactions: [OriV3.MessageReaction]?
    var readPositions: [OriV3.ConversationReadPosition]?
    var skillAssignments: [WorkspaceSkillAssignment]?
    var skills: [OriV3.Skill]?
    var skillRevisions: [OriV3.SkillRevision]?
    var configurations: [OriV3.AgentConfigurationRevision]?
    var summaries: [OriV3.ContextSummary]?
    var conflicts: [OriV3.ConflictingRevision]?
    var agents: [OriV3.AgentProfile] = []
    var conversations: [OriV3.Conversation] = []
    var messages: [OriV3.Message] = []
    var schedules: [OriV3.Automation] = []
    var devices: [OriV3.Device] = []
    var memories: [OriV3.MemoryEntry] = []
    var connections: [OriV3.Connection] = []
    var artifacts: [OriV3.Artifact] = []
    var mcpConnections: [OriV3.McpConnection] = []

    // Возвращает задачу при наличии данных.
    static func task(in tasks: [OriV3.Task], id: UUID, conversationID: UUID) -> OriV3.Task? {
        // Задача должна принадлежать открытому чату: снимок содержит задачи всех разговоров.
        tasks.first { $0.metadata.id == id && $0.conversationId == conversationID }
    }
}

#if os(iOS)
extension WorkspaceSnapshot {
    // Собирает подтверждения, связанные с подготовленными действиями выбранной задачи.
    func taskApprovalCards(for task: OriV3.Task) -> [OriV3.ConversationCard] {
        // Карточка подтверждения ссылается на подготовленное действие, а не напрямую на задачу.
        let actionIDs = Set((preparedActions ?? []).filter { $0.execution.taskId == task.metadata.id }.map(\.metadata.id))
        return (cards ?? []).filter { actionIDs.contains($0.operationId) }
            .sorted { $0.metadata.createdAt > $1.metadata.createdAt }
    }

    // Находит карточку результата по идентификатору задачи.
    func taskResultCard(for task: OriV3.Task) -> OriV3.ConversationCard? {
        cards?.first { $0.operationId == task.metadata.id && $0.kind == "task" }
    }

    // Находит итоговое сообщение завершённого модельного шага без вызовов инструментов.
    func taskResponse(for task: OriV3.Task) -> OriV3.Message? {
        // Ответ с вызовами инструментов относится к промежуточному шагу и не годится для экрана результата.
        guard let lastStep = modelSteps?.filter({ $0.taskId == task.metadata.id }).max(by: {
            ($0.stepIndex, $0.metadata.createdAt) < ($1.stepIndex, $1.metadata.createdAt)
        }), lastStep.state == .completed, lastStep.toolCallsJSON == nil else { return nil }
        return messages.first {
            $0.metadata.id == lastStep.responseMessageId && $0.conversationId == task.conversationId
                && $0.delivery == .completed && !$0.content.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        }
    }
}
#endif
