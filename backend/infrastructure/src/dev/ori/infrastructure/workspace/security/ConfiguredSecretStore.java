// Объединяет конфигурацию владельца установки и изменяемое хранилище секретов. Порты модели и почты
// получают значения через один интерфейс.

package dev.ori.infrastructure.workspace.security;

import dev.ori.application.ports.SecretStore;
import dev.ori.application.workspace.WorkspaceFailure;
import java.util.*;

/** Общие секреты установки имеют приоритет; пользователь не может заменить их через API. */
public final class ConfiguredSecretStore implements SecretStore {
  private final Map<String, String> values;
  private final SecretStore personal;

  // Создаёт `ConfiguredSecretStore` с переданными зависимостями для выполнения его операций.
  public ConfiguredSecretStore(Map<String, String> values, SecretStore personal) {
    this.values = Map.copyOf(values);
    this.personal = personal;
  }

  // Возвращает секрет по `key`.
  public Optional<String> get(String key) {
    if (managed(key)) return Optional.ofNullable(values.get(configurationKey(key)));
    return personal.get(key);
  }

  // Записывает ключ.
  public void put(String key, String value) {
    requirePersonal(key);
    personal.put(key, value);
  }

  // Удаляет секрет по `key`.
  public void remove(String key) {
    requirePersonal(key);
    personal.remove(key);
  }

  // Проверяет условие `managed` для `key`.
  private boolean managed(String key) {
    return key.startsWith("smtp.") && values.containsKey("smtp.host")
        || key.startsWith("provider.") && values.containsKey("provider.key");
  }

  // Определяет результат `configurationKey` по `key`.
  private String configurationKey(String key) {
    if (key.startsWith("provider.ca.")) return "provider.ca";
    if (key.startsWith("provider.")) return "provider.key";
    return key;
  }

  // Возвращает обязательное значение `requirePersonal` по `key` или сообщает об ошибке.
  private void requirePersonal(String key) {
    if (managed(key))
      throw new WorkspaceFailure(
          403, "configuration_managed", "Эту настройку задаёт владелец установки через .env");
  }
}
