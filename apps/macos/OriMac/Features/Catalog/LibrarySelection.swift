// Хранит выбор объекта библиотеки для перехода к его содержимому.

import OriDesign
import Foundation
import Observation

@MainActor
@Observable
final class LibrarySelection {
    var selectedID: UUID?
    var search = ""
    // Очищает выбор.
    func clear() {
        selectedID = nil
        search = ""
    }
}
