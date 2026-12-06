// Предоставляет общий вызов копирования текста поверх системных буферов обмена iOS и macOS.

#if os(iOS)
import UIKit
#else
import AppKit
#endif

@MainActor
enum WorkspaceClipboard {
    // Копирует текст.
    static func copy(_ text: String) {
        #if os(iOS)
        UIPasteboard.general.string = text
        #else
        NSPasteboard.general.clearContents()
        NSPasteboard.general.setString(text, forType: .string)
        #endif
    }
}
