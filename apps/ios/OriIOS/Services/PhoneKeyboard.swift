// Даёт интерфейсу управление клавиатурой в сценариях ввода.

import UIKit

@MainActor
enum PhoneKeyboard {
    // Закрывает результат операции `dismiss`.
    static func dismiss() {
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
    }
}
