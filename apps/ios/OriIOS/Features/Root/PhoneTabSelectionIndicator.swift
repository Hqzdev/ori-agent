// Отображает выбранную вкладку и её переход при смене раздела.

import OriDesign
import SwiftUI
import UIKit

struct PhoneTabSelectionBounds: PreferenceKey {
    static var defaultValue: Anchor<CGRect>? { nil }

    // Сворачивает значение.
    static func reduce(value: inout Anchor<CGRect>?, nextValue: () -> Anchor<CGRect>?) {
        if let next = nextValue() { value = next }
    }
}

/// The track stays mounted while the capsule moves to the selected button's measured frame.
struct PhoneTabSelectionIndicator: UIViewRepresentable {
    let target: CGRect
    let color: Color
    let reduceMotion: Bool

    // Создаёт системное представление для встраивания в SwiftUI.
    func makeUIView(context: Context) -> Track { Track() }

    // Передаёт изменившееся состояние SwiftUI в уже созданное системное представление.
    func updateUIView(_ track: Track, context: Context) {
        track.move(to: target, color: UIColor(color), reduceMotion: reduceMotion)
    }

    final class Track: UIView {
        let capsule = UIView()

        // Создаёт `Track` из `frame`.
        override init(frame: CGRect) {
            super.init(frame: frame)
            isUserInteractionEnabled = false
            accessibilityElementsHidden = true
            addSubview(capsule)
        }

        // Создаёт `Track` из `coder`.
        @available(*, unavailable)
        required init?(coder: NSCoder) { fatalError() }

        // Перемещает данные для `move` с учётом `target`.
        func move(to target: CGRect, color: UIColor, reduceMotion: Bool) {
            capsule.backgroundColor = color
            capsule.layer.cornerRadius = target.height / 2
            let layer = capsule.layer
            if reduceMotion { layer.removeAnimation(forKey: "selection") }
            guard capsule.frame != target else { return }

            let previous = layer.presentation()?.frame ?? capsule.frame
            let shouldSlide = !reduceMotion && !capsule.frame.isEmpty && !previous.isEmpty && !target.isEmpty
            UIView.performWithoutAnimation { self.capsule.frame = target }
            guard shouldSlide else {
                layer.removeAnimation(forKey: "selection")
                return
            }

            let position = CABasicAnimation(keyPath: "position")
            position.fromValue = CGPoint(x: previous.midX, y: previous.midY)
            position.toValue = layer.position
            let bounds = CABasicAnimation(keyPath: "bounds.size")
            bounds.fromValue = previous.size
            bounds.toValue = target.size
            let slide = CAAnimationGroup()
            slide.animations = [position, bounds]
            slide.duration = OriInterfaceMotion.Duration.quick
            slide.timingFunction = CAMediaTimingFunction(name: .easeOut)
            layer.add(slide, forKey: "selection")
        }
    }
}
