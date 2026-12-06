// Универсальная обёртка записи Java v2. Добавляет идентификаторы, владельца, проект, родителя,
// версию и времена к типизированным данным.

package dev.ori.core.workspace;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Общие данные записи не зависят от способа хранения. */
public record Entity<T>(
    UUID id,
    UUID ownerId,
    UUID projectId,
    UUID parentId,
    long version,
    Instant createdAt,
    Instant updatedAt,
    T data) {
  // Собирает исходные данные для `Entity`, включая `id`, `ownerId`, `projectId`.
  public Entity {
    Objects.requireNonNull(id);
    Objects.requireNonNull(ownerId);
    Objects.requireNonNull(createdAt);
    Objects.requireNonNull(updatedAt);
    Objects.requireNonNull(data);
    if (version < 0) throw new IllegalArgumentException("Отрицательная версия");
  }

  // Меняет значение.
  public Entity<T> change(T value, Instant now) {
    return new Entity<>(id, ownerId, projectId, parentId, version + 1, createdAt, now, value);
  }
}
