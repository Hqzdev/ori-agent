// Порт кодирования и чтения JSON. Нужен прикладному слою для сохранения структур и обмена с
// адаптерами.

package dev.blot.application.ports;

/** JSON остаётся инфраструктурной подробностью. */
public interface JsonCodec {
  String write(Object value);

  <T> T read(String text, Class<T> type);

  <T> T convert(Object value, Class<T> type);
}
