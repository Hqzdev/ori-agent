// Хранит выбор объекта библиотеки для перехода к его содержимому.

import BlotDesign
import Foundation
import Observation

@MainActor
@Observable
final class LibrarySelection {
    var selectedID: UUID?
    var search = ""
    func clear() {
        selectedID = nil
        search = ""
    }
}
