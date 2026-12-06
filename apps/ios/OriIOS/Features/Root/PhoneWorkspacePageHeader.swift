// Показывает заголовок и действия, относящиеся к открытому экрану рабочего пространства.

import OriDomain
import OriDesign
import SwiftUI

struct PhoneWorkspacePageHeader: View {
    let route: WorkspaceRoute
    @Environment(WorkspaceStore.self) private var store

    // Проверяет условие `isUsed` для `route`.
    static func isUsed(on route: WorkspaceRoute) -> Bool {
        !route.isAuthentication && ![WorkspaceRoute.chats, .archivedChats, .agents, .chat, .search,
                                     .newChat, .createAgent, .editAgent, .connections].contains(route)
    }

    // Подбирает заголовок для отображения с учётом `route`.
    static func title(for route: WorkspaceRoute, store: WorkspaceStore) -> String {
        switch route {
        case .settings: store.t("Settings")
        case .file: store.selectedFile?.name ?? store.t("Files")
        case .running: store.t("Tasks")
        case .approval: store.t("Review prepared action")
        case .result: store.t("Result")
        case .offline: store.t("Computer offline")
        default: PhoneSettingsCatalog.title(for: route).map { store.settingsText($0) } ?? store.t(route.title)
        }
    }

    var body: some View {
        PhonePageHeader(title: Self.title(for: route, store: store),
                        back: store.history.isEmpty ? nil : { store.back() }) {
            if route == .settings {
                Button { store.navigate(.settingsProfile) } label: {
                    PhoneProfileAvatar(data: store.profile.avatar, size: 36).frame(width: 44, height: 44).oriHitArea()
                }.buttonStyle(OriHitTargetButtonStyle()).accessibilityLabel(store.settingsText("Profile"))
            } else if route == .schedules {
                PhoneGlassCircleButton(symbol: "plus", title: store.t("New schedule")) { store.navigate(.createSchedule) }
            } else if route == .running, let task = store.focusedTask {
                PhoneTaskMenu(task: task)
            } else if store.isPreview, [.running, .result].contains(route) {
                Menu {
                    Button(store.t("Task details")) { store.navigate(.running) }
                    Button(store.t("Review prepared action")) { store.navigate(.approval) }
                    Button(store.t("Result")) { store.navigate(.result) }
                } label: {
                    OriIcon(symbol: "ellipsis").frame(width: 44, height: 44).oriHitArea()
                }.accessibilityLabel(store.t("More options"))
            }
        }
    }
}

struct PhoneTaskMenu: View {
    let task: OriV3.Task
    @Environment(WorkspaceStore.self) private var store

    var body: some View {
        let canReview = !store.snapshot.taskApprovalCards(for: task).isEmpty
        // Экран результата доступен и при неуспешном завершении, чтобы можно было открыть итоговое состояние задачи.
        let canViewResult = [.completed, .failed, .canceled].contains(task.state)
        if canReview || canViewResult {
            Menu {
                if canReview {
                    Button(store.t("Review prepared action")) { store.openTaskPage(.approval, task: task) }
                }
                if canViewResult {
                    Button(store.t("Result")) { store.openTaskPage(.result, task: task) }
                }
            } label: {
                OriIcon(symbol: "ellipsis").frame(width: 44, height: 44).oriHitArea()
            }.accessibilityLabel(store.t("More options"))
        }
    }
}
