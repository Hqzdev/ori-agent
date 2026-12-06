// Показывает задачи активного разговора и действия, доступные в текущем состоянии выполнения.

import OriDesign
import OriDomain
import OriWorkspace
import SwiftUI

struct WorkspaceTaskExecutionView: View {
    var taskID: UUID? = nil
    @Environment(WorkspaceStore.self) private var store
    @State private var goal = ""
    @State private var executorID: UUID?
    @State private var projectID: UUID?
    // Экран показывает либо задачи чата, либо одну выбранную задачу. Новые запуски находятся сверху.
    private var tasks: [OriV3.Task] {
        let tasks = (store.snapshot.tasks ?? []).filter { task in
            if let taskID { return task.metadata.id == taskID }
            return task.conversationId == store.selectedConversationID
        }
            .sorted { $0.metadata.createdAt > $1.metadata.createdAt }
        #if os(iOS)
        if let focusedTask = store.focusedTask, tasks.contains(where: { $0.metadata.id == focusedTask.metadata.id }) {
            return [focusedTask]
        }
        #endif
        return tasks
    }
    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            WorkspaceHeading(title: "Tasks")
            WorkspaceNativeProjectButton()
            TextField(store.language == "ru" ? "Что нужно сделать?" : "What needs to be done?", text: $goal, axis: .vertical)
                .textFieldStyle(WorkspacePanelTextFieldStyle()).lineLimit(2...6)
            if store.deviceCommands != nil, store.currentConversation?.kind != .group {
                WorkspaceChoice(title: store.language == "ru" ? "Где выполнить" : "Run on", selection: $executorID,
                    options: [.init(nil, store.language == "ru" ? "Это устройство" : "This device")] + (store.snapshot.pairedDevices ?? []).filter { !$0.revoked && $0.kind == .desktop }.map { .init(Optional($0.id), $0.name) })
            }
            WorkspaceChoice(title: store.language == "ru" ? "Проект" : "Project", selection: $projectID,
                options: [.init(nil, store.language == "ru" ? "Без проекта" : "No project")] + (store.snapshot.projects ?? []).filter { $0.repositoryPath == "device:" + (executorID ?? store.snapshot.localDeviceID ?? UUID()).uuidString }.map { .init(Optional($0.metadata.id), $0.name) })
            .onChange(of: executorID) { _, _ in projectID = nil }
            Button(store.t("Start")) {
                let submitted = goal
                let conversationID = store.selectedConversationID
                _Concurrency.Task {
                    // Пользователь мог переключить чат до начала асинхронной отправки.
                    guard store.selectedConversationID == conversationID else { return }
                    let success = if let executorID { await store.delegateTask(goal: submitted, deviceID: executorID, projectID: projectID) } else { await store.createTask(goal: submitted, projectID: projectID) }
                    // Пока задача создавалась, пользователь мог уже начать вводить новую цель.
                    if success, goal == submitted { goal = "" }
                }
            }.buttonStyle(WorkspaceButtonStyle()).disabled(store.busy || goal.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            ForEach(tasks, id: \.metadata.id) { task in
                WorkspaceCard {
                    if let revisionID = task.skillRevisionId,
                       let revision = store.snapshot.skillRevisions?.first(where: { $0.metadata.id == revisionID }),
                       let skill = store.snapshot.skills?.first(where: { $0.metadata.id == revision.skillId }) {
                        OriLabel(skill.name, symbol: "shippingbox").foregroundStyle(.purple)
                        Text(revision.metadata.createdAt, format: .dateTime.day().month().hour().minute().second()).font(.caption).foregroundStyle(.secondary)
                    }
                    if let title = operationTitle(for: task) {
                        Text(title).font(.headline)
                        DisclosureGroup(store.language == "ru" ? "Подробности" : "Details") {
                            Text(task.goal).font(.caption).textSelection(.enabled)
                        }
                    } else {
                        Text(task.goal).font(.headline).textSelection(.enabled)
                    }
                    HStack {
                        WorkspaceTaskStateLabel(state: task.state).font(.callout).foregroundStyle(.secondary)
                        #if os(iOS)
                        if store.focusedTask == nil {
                            Spacer()
                            PhoneTaskMenu(task: task)
                        }
                        #endif
                    }
                    let local = task.execution.executorDeviceId == store.snapshot.localDeviceID && (task.executionMode == .local_owned || task.executionMode == .delegated)
                    if !local, task.executionMode == .delegated {
                        Text(store.language == "ru" ? "Ожидает выбранный Mac. Ori на Mac должен быть открыт; результат появится после синхронизации." : "Waiting for the selected Mac. Ori must be open there; results appear after sync.").font(.caption).foregroundStyle(.secondary)
                    }
                    if !local, task.execution.originDeviceId == store.snapshot.localDeviceID, ![.completed, .failed, .canceled].contains(task.state) {
                        Button(store.t("Stop task"), role: .destructive) { control(.stop, task: task) }.disabled(store.busy)
                    }
                    if local, ![.completed, .failed, .canceled].contains(task.state) {
                        HStack {
                            if [.queued, .running, .planning].contains(task.state) {
                                Button(store.t("Pause")) { control(.pause, task: task) }
                            } else if [.paused, .interrupted, .waiting_user].contains(task.state) {
                                Button(store.t("Resume")) { control(.start, task: task) }
                            }
                            Button(store.t("Stop task"), role: .destructive) { control(.stop, task: task) }
                        }.buttonStyle(WorkspaceButtonStyle(.secondary)).disabled(store.busy)
                    }
                    if task.state == .interrupted {
                        Text(store.language == "ru" ? "Прогресс сохранён. Если результат внешнего действия неизвестен, сначала проверьте его в подключении приложения." : "Progress is saved. Resolve any unknown external action outcome in its app connection before continuing.")
                            .font(.caption).foregroundStyle(.secondary)
                    }
                }
            }
            WorkspaceFeedback()
        }.frame(maxWidth: 780, alignment: .leading).frame(maxWidth: .infinity)
    }
    // Определяет результат `operationTitle` по `task`.
    private func operationTitle(for task: OriV3.Task) -> String? {
        let ru = store.language == "ru"
        switch task.goal {
        case "Файлы сессии · workspace_write_file": return ru ? "Сохранение файла" : "Save file"
        case "drive_create":
            guard store.snapshot.preparedActions?.contains(where: {
                $0.execution.taskId == task.metadata.id && $0.toolId == task.goal
            }) == true else { return nil }
            return ru ? "Создание файла в Google Drive" : "Create file in Google Drive"
        default: return nil
        }
    }
    // Обрабатывает системное событие `control` с параметрами `action`, `task`.
    private func control(_ action: WorkspaceAction, task: OriV3.Task) {
        _Concurrency.Task { await store.perform(action, task: task) }
    }
}
