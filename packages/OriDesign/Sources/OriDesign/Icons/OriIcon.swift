// Рисует выбранный знак в общих элементах интерфейса.

import SwiftUI

public enum OriIconSize {
    public static let inline: CGFloat = 14
    public static let control: CGFloat = 18
    public static let navigation: CGFloat = 20
    public static let prominent: CGFloat = 24
    public static let illustration: CGFloat = 28
}

public struct OriIcon: View {
    private let glyph: OriGlyph
    private let size: CGFloat
    @ScaledMetric(relativeTo: .body) private var scale: CGFloat = 1

    // Создаёт `OriIcon` с указанными значениями `glyph`, `size`.
    public init(_ glyph: OriGlyph, size: CGFloat = 20) {
        self.glyph = glyph
        self.size = size
    }

    // Создаёт `OriIcon` с указанными значениями `symbol`, `size`.
    public init(symbol: String, size: CGFloat = 20) {
        self.glyph = OriGlyph(symbol: symbol)
        self.size = size
    }

    // Возвращает изображение по `glyph`.
    public static func image(_ glyph: OriGlyph) -> Image {
        Image(glyph.assetName, bundle: .module).renderingMode(.template)
    }

    public var body: some View {
        Self.image(glyph)
            .resizable().scaledToFit().frame(width: size * scale, height: size * scale)
            .accessibilityHidden(true)
    }
}

public struct OriLabel: View {
    private let title: String
    private let symbol: String
    private let size: CGFloat

    // Создаёт `OriLabel` с указанными значениями `title`, `symbol`, `size`.
    public init(_ title: String, symbol: String, size: CGFloat = 20) {
        self.title = title; self.symbol = symbol; self.size = size
    }

    public var body: some View {
        Label { Text(LocalizedStringKey(title)) } icon: { OriIcon(symbol: symbol, size: size) }
    }
}

public struct OriIconButton: View {
    private let title: String
    private let symbol: String
    private let action: () -> Void
    private let size: CGFloat

    // Собирает исходные данные для `OriIconButton`, включая `title`, `symbol`, `size`.
    public init(_ title: String, symbol: String, size: CGFloat = OriIconSize.navigation, action: @escaping () -> Void) {
        self.title = title; self.symbol = symbol; self.size = size; self.action = action
    }

    public var body: some View {
        Button(action: action) { OriLabel(title, symbol: symbol, size: size) }
    }
}
