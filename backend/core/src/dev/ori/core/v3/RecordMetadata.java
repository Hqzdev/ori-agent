// Объединяет идентификатор, владельца и версию записи для хранения и репликации.

package dev.ori.core.v3;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RecordMetadata(
    UUID id, UUID ownerId, UUID workspaceId, long version, Instant createdAt, Instant updatedAt) {
  // Проверяет обязательные поля и неотрицательные значения перед созданием записи.
  public RecordMetadata {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(ownerId, "ownerId");
    if (version < 0) throw new IllegalArgumentException("version must be nonnegative");
    Objects.requireNonNull(createdAt, "createdAt");
    Objects.requireNonNull(updatedAt, "updatedAt");
  }
}
