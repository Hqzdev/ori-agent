// Реализует чтение, запись и удаление секретов в macOS Keychain через MacPlatformBridge.

package dev.ori.infrastructure.workspace.security;

import dev.ori.application.ports.SecretStore;
import dev.ori.infrastructure.workspace.execution.MacPlatformBridge;
import java.util.*;

/** Секреты приходят через приватный канал приложения, без публичного CLI чтения Keychain. */
public final class MacKeychainSecretStore implements SecretStore {
  private final MacPlatformBridge bridge;

  // Создаёт `MacKeychainSecretStore` из `bridge`.
  public MacKeychainSecretStore(MacPlatformBridge bridge) {
    this.bridge = bridge;
  }

  // Возвращает секрет по `key`.
  public Optional<String> get(String key) {
    return Optional.ofNullable((String) bridge.request("secret.get", Map.of("key", key)));
  }

  // Записывает ключ.
  public void put(String key, String value) {
    bridge.request("secret.put", Map.of("key", key, "value", value));
  }

  // Удаляет секрет по `key`.
  public void remove(String key) {
    bridge.request("secret.remove", Map.of("key", key));
  }
}
