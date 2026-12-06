// Порт кодирования и чтения JSON. Нужен прикладному слою для сохранения структур и обмена с
// адаптерами.

package dev.ori.application.ports;

/** JSON остаётся инфраструктурной подробностью. */
public interface JsonCodec {
  // Записывает значение.
  String write(Object value);

  // Читает текст.
  <T> T read(String text, Class<T> type);

  // Преобразует значение.
  <T> T convert(Object value, Class<T> type);
}
