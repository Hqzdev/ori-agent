// Связывает отображение персонажа с текущей реакцией в интерфейсе.

//
//  OriView.swift
//  OriMac
//
//  Mac adapter for the shared character in OriDesign. It adds what only the Mac has —
//  the pointer the eyes follow — and feeds the character app state: Reduce Motion from the
//  system and Appearance settings, and stimuli addressed to this character's context.
//

import AppKit
import OriDesign
import SwiftUI

struct OriView: View {
    var role: AgentRole = .ori
    var state: OriState = .idle
    var size: CGFloat = 40
    var replay: Int = 0
    var framing: OriFraming = .stage
    /// Eyes track the mouse while it is within 240 pt (while resting).
    var followsPointer = false
    /// nil = automatic: lively for a free-standing Ori of 56 pt and up, subtle otherwise.
    var behavior: OriBehavior? = nil
    /// Clicking him plays a reaction (only where he is not inside another button).
    var tappable = false
    /// Start with «Peek in» the first time he appears.
    var intro = false
    var context: OriContext = .gallery

    @Environment(AppState.self) private var app
    @Environment(\.accessibilityReduceMotion) private var systemReduceMotion

    private var reduced: Bool { systemReduceMotion || app.settings.reduceMotion }

    private var resolvedBehavior: OriBehavior {
        if let behavior { return behavior }
        return framing == .stage && size >= 56 ? .lively : .subtle
    }

    /// Only stimuli for this character's screen reach it.
    private var stimulus: OriStimulusEvent? {
        let event = app.oriStimulus
        guard event.context == context, event.kind != .none else { return nil }
        return OriStimulusEvent(kind: event.kind, id: event.id)
    }

    var body: some View {
        OriCharacterView(
            role: role.oriRole, state: state, size: size, replay: replay, framing: framing,
            behavior: resolvedBehavior, reduceMotion: reduced, intro: intro, tappable: tappable,
            stimulus: stimulus, followsPointer: followsPointer, pointer: { @MainActor in MacPointer.location() },
            accessibilityLabel: role == .ori ? "Ori · \(state.title)" : "\(role.title) · \(state.title)")
    }
}

/// Mouse location in the key window's content coordinates (top-left origin), which matches the
/// `.global` frames SwiftUI reports for views in that window.
enum MacPointer {
    // Возвращает результат `location` для текущего состояния `MacPointer`.
    static func location() -> CGPoint? {
        guard let window = NSApp.keyWindow, let content = window.contentView else { return nil }
        let mouse = window.mouseLocationOutsideOfEventStream
        return CGPoint(x: mouse.x, y: content.bounds.height - mouse.y)
    }
}

extension AgentRole {
    /// The character accessory for this role.
    var oriRole: OriRole { OriRole(rawValue: rawValue) ?? .ori }
}

extension OriState {
    // Определяет результат `from` по `state`.
    static func from(_ state: WorkState) -> OriState {
        switch state {
        case .running, .writing: .working
        case .reviewing: .planning
        case .permission: .waiting
        case .blocked: .blocked
        case .done: .happy
        case .idle: .idle
        }
    }
}
