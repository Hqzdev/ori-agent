// Привязывает действия iPhone к маршрутам рабочего пространства.

import Foundation
import Observation
import SwiftUI
import UIKit

@MainActor @Observable
final class PhoneWorkspaceNavigation {
    var filesQuery = ""
    var scheduleDate = Date()
    private let selectionFeedback = UISelectionFeedbackGenerator()
    #if DEBUG
    private var tabActivationCount = 0
    let tabInteractionRecorder = PhoneTabInteractionRecorder()
    #endif
    private var positions: [WorkspaceRoute: ScrollPosition] = [:]
    private var offsets: [WorkspaceRoute: CGFloat] = [:]

    // Активирует вкладку.
    func activateTab(_ route: WorkspaceRoute) {
        #if DEBUG
        tabActivationCount += 1
        tabInteractionRecorder?.tapped(route, sequence: tabActivationCount)
        #endif
        selectionFeedback.selectionChanged()
        selectionFeedback.prepare()
        #if DEBUG
        tabInteractionRecorder?.requestedFeedback(route, sequence: tabActivationCount)
        #endif
    }

    #if DEBUG
    // Записывает данные для `recordRouteFeedback` с учётом `route`.
    func recordRouteFeedback(_ route: WorkspaceRoute) {
        tabInteractionRecorder?.requestedFeedback(route, sequence: tabActivationCount)
    }
    #endif

    // Возвращает позицию по `route`.
    func position(for route: WorkspaceRoute) -> Binding<ScrollPosition> {
        Binding(get: { self.positions[route] ?? ScrollPosition(edge: .top) },
                set: { self.positions[route] = $0 })
    }

    // Записывает данные для `recordOffset` с учётом `offset`.
    func recordOffset(_ offset: CGFloat, for route: WorkspaceRoute) { offsets[route] = offset }

    // Восстанавливает позицию.
    func restorePosition(for route: WorkspaceRoute) {
        guard let offset = offsets[route] else { return }
        var position = ScrollPosition(edge: .top)
        position.scrollTo(y: offset)
        positions[route] = position
    }

    // Сбрасывает переход между экранами.
    func reset() { positions = [:]; offsets = [:]; filesQuery = ""; scheduleDate = Date() }
}
