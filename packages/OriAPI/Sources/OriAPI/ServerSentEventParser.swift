// Собирает данные потока SSE в отдельные события перед декодированием полезной нагрузки.

import Foundation

/// Разделяет SSE по пустой строке и сохраняет многострочное data, включая CRLF.
struct ServerSentEventParser {
    // Байты копятся до конца строки, чтобы не разделить многобайтовый символ при декодировании UTF-8.
    private var line = Data()
    private var data = ""
    private var previousWasCarriageReturn = false
    private let limit = 1_048_576

    // Принимает следующий байт SSE и возвращает событие, когда получена разделяющая строка.
    mutating func append(_ byte: UInt8) throws -> String? {
        // CR уже завершил строку. LF из пары CRLF не должен превратиться в пустую строку и завершить событие.
        if byte == 10 && previousWasCarriageReturn {
            previousWasCarriageReturn = false
            return nil
        }
        previousWasCarriageReturn = byte == 13
        if byte == 10 || byte == 13 { return try finishLine() }
        line.append(byte)
        guard line.count <= limit else { throw URLError(.dataLengthExceedsMaximum) }
        return nil
    }

    // Разбирает строку SSE и собирает поля data в единое событие.
    private mutating func finishLine() throws -> String? {
        let text = String(decoding: line, as: UTF8.self)
        line.removeAll(keepingCapacity: true)
        if text.isEmpty {
            guard !data.isEmpty else { return nil }
            let result = data
            data = ""
            return result
        }
        guard text.hasPrefix("data:") else { return nil }
        var value = String(text.dropFirst(5))
        if value.hasPrefix(" ") { value.removeFirst() }
        if !data.isEmpty { data += "\n" }
        data += value
        guard data.utf8.count <= limit else { throw URLError(.dataLengthExceedsMaximum) }
        return nil
    }
}
