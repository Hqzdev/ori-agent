// Порт для сохранения, чтения и удаления физических данных артефактов. Прикладные сервисы получают
// дескрипторы содержимого через этот интерфейс.

package dev.ori.application.ports;

public interface ArtifactStore {
  record Stored(String hash, String relativePath) {}

  // Записывает содержимое.
  Stored write(byte[] content);

  // Читает артефакт.
  byte[] read(String relativePath, String expectedHash, int offset, int length);

  // Удаляет данные для `removeUnused` с учётом `referenced`.
  void removeUnused(java.util.Set<String> referenced, java.time.Instant olderThan);
}
