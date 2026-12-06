// Порт чтения и записи конфиденциальных настроек. Используется, например, для модельного ключа и
// SMTP.

package dev.ori.application.ports;

import java.util.Optional;

/** Секреты не сохраняются в общей базе и не выдаются клиентским GET. */
public interface SecretStore {
  // Возвращает секрет по `key`.
  Optional<String> get(String key);

  // Записывает ключ.
  void put(String key, String value);

  // Удаляет секрет по `key`.
  void remove(String key);
}
