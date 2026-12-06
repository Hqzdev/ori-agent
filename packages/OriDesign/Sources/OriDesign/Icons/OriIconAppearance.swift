// Описывает внешний вид значка независимо от того, где он используется.

#if os(iOS)
import UIKit

@MainActor
public enum OriIconAppearance {
    // Настраивает переход между экранами.
    public static func configureNavigation() {
        let image = UIImage(named: OriGlyph.chevronLeft.assetName, in: .module, compatibleWith: nil)?
            .withRenderingMode(.alwaysTemplate)
        UINavigationBar.appearance().backIndicatorImage = image
        UINavigationBar.appearance().backIndicatorTransitionMaskImage = image
    }
}
#endif
