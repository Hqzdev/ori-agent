// Задаёт общие параметры переходов, которые используют рабочие экраны Apple.

//
//  Motion.swift
//  Ori
//
//  One motion system for the Mac and iPhone apps. Every animation uses these tokens so timing
//  stays consistent. Animations are springs without bounce: they start on the same frame as the
//  input, settle with a natural ease-out and retarget from the current velocity when the user
//  repeats an action mid-flight. Movement is limited to short shifts and fades.
//

import OriDesign
import SwiftUI

typealias KMotion = OriInterfaceMotion

extension AnyTransition {
    /// Fade with a short shift that starts on the side of `edge` and ends in place.
    /// Определяет результат `kShift` по `edge`.
    static func kShift(from edge: Edge) -> AnyTransition {
        let distance = KMotion.shift
        let offset: CGSize = switch edge {
        case .top: CGSize(width: 0, height: -distance)
        case .bottom: CGSize(width: 0, height: distance)
        case .leading: CGSize(width: -distance, height: 0)
        case .trailing: CGSize(width: distance, height: 0)
        }
        return .opacity.combined(with: .offset(offset))
    }

    /// Content appearing in place: rises into position while fading in.
    static var kAppear: AnyTransition { kShift(from: .bottom) }
    /// Banners and popovers attached to the top: settle downward.
    static var kNotice: AnyTransition { kShift(from: .top) }
    /// Side panels that enter from a window edge.
    /// Определяет результат `kPanel` по `edge`.
    static func kPanel(_ edge: Edge) -> AnyTransition { .move(edge: edge).combined(with: .opacity) }
}

// MARK: - Reduce Motion

extension View {
    /// Root of a window: publishes `oriReduceMotion` and, when it is on, removes every animation
    /// below so state changes apply instantly. `preference` is the in-app Reduce motion setting.
    /// Формирует `kMotionRoot` для показа на экране.
    func kMotionRoot(reduceMotion preference: Bool = false) -> some View {
        modifier(KMotionRoot(preference: preference))
    }

    /// Animates `value` changes with a motion token unless Reduce Motion is on.
    /// Формирует `kAnimation` для показа на экране.
    func kAnimation<V: Equatable>(_ animation: Animation = KMotion.standard, value: V) -> some View {
        modifier(KAnimationModifier(animation: animation, value: value))
    }
}

private struct KMotionRoot: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var system
    let preference: Bool

    // Добавляет к переданному представлению поведение модификатора `KMotionRoot`.
    func body(content: Content) -> some View {
        let reduced = system || preference
        content
            .transaction { if reduced { $0.animation = nil; $0.disablesAnimations = true } }
            .environment(\.oriReduceMotion, reduced)
    }
}

private struct KAnimationModifier<V: Equatable>: ViewModifier {
    @Environment(\.oriReduceMotion) private var reduceMotion
    let animation: Animation
    let value: V

    // Добавляет к переданному представлению поведение модификатора `KAnimationModifier`.
    func body(content: Content) -> some View {
        content.animation(reduceMotion ? nil : animation, value: value)
    }
}

/// Runs `body` inside `withAnimation` unless Reduce Motion is on.
/// Определяет результат `withKAnimation` по `reduceMotion`, `animation`.
@MainActor func withKAnimation<Result>(_ reduceMotion: Bool, _ animation: Animation? = nil,
                                       _ body: () throws -> Result) rethrows -> Result {
    try withAnimation(reduceMotion ? nil : (animation ?? KMotion.standard), body)
}
