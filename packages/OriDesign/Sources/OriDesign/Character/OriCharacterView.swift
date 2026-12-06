// Отображает персонажа Ori для входного состояния и параметров оформления.

//
//  OriCharacterView.swift
//  OriDesign
//
//  The animated character. It receives its state and events as parameters and knows nothing
//  about app state or the network. Platform adapters add input such as pointer tracking.
//  Animation stops while the view is off screen or the scene is inactive; with Reduce Motion
//  the character shows a still pose for its state.
//

import SwiftUI

public struct OriCharacterView: View {
    private let role: OriRole
    private let state: OriState
    private let size: CGFloat
    private let replay: Int
    private let framing: OriFraming
    private let behavior: OriBehavior
    private let reduceMotion: Bool
    private let intro: Bool
    private let tappable: Bool
    private let stimulus: OriStimulusEvent?
    private let followsPointer: Bool
    private let pointer: (@MainActor () -> CGPoint?)?
    private let label: String

    @Environment(\.scenePhase) private var scenePhase
    @State private var started = Date()
    @State private var blinkStarted: Date?
    @State private var finished = false
    @State private var introPlayed = false
    @State private var frame: CGRect = .zero
    @State private var director = OriDirector()
    @State private var visible = false

    /// - Parameters:
    ///   - behavior: `.lively` for a hero character, `.subtle` for avatars, `.none` to play `state` only.
    ///   - reduceMotion: system or in-app setting; shows a still pose.
    ///   - stimulus: latest event for this character; a new `id` triggers a reaction.
    ///   - followsPointer: eyes follow `pointer` while resting.
    ///   - pointer: pointer location in the global coordinate space, if the platform has one.
    /// Собирает исходные данные для `OriCharacterView`, включая `role`, `state`, `size`.
    public init(role: OriRole = .ori, state: OriState = .idle, size: CGFloat = 40, replay: Int = 0,
                framing: OriFraming = .stage, behavior: OriBehavior = .subtle, reduceMotion: Bool = false,
                intro: Bool = false, tappable: Bool = false, stimulus: OriStimulusEvent? = nil,
                followsPointer: Bool = false, pointer: (@MainActor () -> CGPoint?)? = nil, accessibilityLabel: String? = nil) {
        self.role = role
        self.state = state
        self.size = size
        self.replay = replay
        self.framing = framing
        self.behavior = reduceMotion ? .none : behavior
        self.reduceMotion = reduceMotion
        self.intro = intro
        self.tappable = tappable
        self.stimulus = stimulus
        self.followsPointer = followsPointer
        self.pointer = pointer
        self.label = accessibilityLabel ?? "Ori · \(state.title)"
    }

    private var active: Bool { scenePhase == .active && visible }
    /// The director takes over whenever the agent has nothing to say.
    private var ambient: Bool { state == .idle && behavior != .none }

    public var body: some View {
        Group {
            if reduceMotion {
                OriDrawing(role: role, pose: OriMotion.restingPose(state: state), framing: framing)
            } else {
                TimelineView(.animation(minimumInterval: 1 / 30,
                                        paused: !active || (!ambient && finished && !followsPointer))) { timeline in
                    let current = ambient ? director.act : state
                    let since = ambient ? director.actStart : started
                    let elapsed = max(0, timeline.date.timeIntervalSince(since))
                    let effective: OriState = !ambient && state == .idle && elapsed > 300 ? .sleep : current
                    let pose = adjusted(
                        OriMotion.pose(state: effective, elapsed: elapsed,
                                        blink: effective == .sleep ? 1 : blink(at: timeline.date),
                                        variant: ambient ? director.variant : 0),
                        state: effective)
                    OriDrawing(role: role, pose: pose, framing: framing, elapsed: elapsed)
                }
            }
        }
        .frame(width: size, height: size)
        .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { value in
            frame = value
            director.frame = value
        }
        .modifier(OriTapReaction(enabled: tappable && ambient) { director.poke() })
        .onAppear {
            visible = true
            director.pointer = pointer
        }
        .onDisappear { visible = false }
        .accessibilityElement()
        .accessibilityLabel(label)
        .accessibilityAddTraits(.isImage)
        .task(id: "\(state.rawValue)-\(replay)-\(reduceMotion)-\(active)") {
            guard active, !reduceMotion else { return }
            started = Date(); finished = false
            if let duration = state.duration {
                try? await Task.sleep(for: .seconds(duration))
                if !Task.isCancelled { finished = true }
            }
        }
        .task(id: "\(ambient)-\(behavior)-\(active)") {
            guard ambient && active else { return }
            director.framing = framing
            director.pointer = pointer
            let playIntro = intro && !introPlayed
            introPlayed = true
            await director.run(behavior, intro: playIntro)
        }
        .task(id: "\(reduceMotion)-\(active)") {
            guard !reduceMotion && active else { blinkStarted = nil; return }
            while !Task.isCancelled {
                do { try await Task.sleep(for: .seconds(Double.random(in: 3...5))) } catch { return }
                blinkStarted = Date()
            }
        }
        .onChange(of: stimulus) { _, event in
            guard let event, active, ambient, behavior == .lively else { return }
            director.stimulate(event.kind)
        }
    }

    /// While resting, a nearby pointer pulls his gaze.
    /// Определяет результат `adjusted` по `pose`, `state`.
    private func adjusted(_ pose: OriPose, state: OriState) -> OriPose {
        guard followsPointer, state == .idle || state == .planning, let point = pointer?() else { return pose }
        let eye = OriDrawing.eyeCenter(in: frame, framing: framing)
        let dx = point.x - eye.x, dy = point.y - eye.y
        let distance = hypot(dx, dy)
        guard distance < 240 else { return pose }
        var copy = pose
        if distance < 8 { copy.gazeX = 0; copy.gazeY = 0 } else { copy.gazeX = dx / distance; copy.gazeY = dy / distance }
        return copy
    }

    // Определяет результат `blink` по `date`.
    private func blink(at date: Date) -> Double {
        guard let start = blinkStarted else { return 1 }
        let elapsed = date.timeIntervalSince(start)
        guard elapsed >= 0 && elapsed < 0.24 else { return 1 }
        return abs(elapsed - 0.12) / 0.12
    }
}

/// Adds a click or tap reaction only where the character is not part of another control.
private struct OriTapReaction: ViewModifier {
    let enabled: Bool
    let action: () -> Void

    // Добавляет к переданному представлению поведение модификатора `OriTapReaction`.
    func body(content: Content) -> some View {
        if enabled { content.contentShape(Rectangle()).onTapGesture(perform: action) } else { content }
    }
}
