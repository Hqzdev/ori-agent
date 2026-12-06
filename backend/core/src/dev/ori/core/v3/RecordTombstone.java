// Сохраняет факт удаления, чтобы оно дошло до других устройств при синхронизации.

package dev.ori.core.v3;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RecordTombstone(
    RecordMetadata metadata,
    String recordKind,
    UUID recordId,
    UUID deletedByDeviceId,
    Instant deletedAt) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public RecordTombstone {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(recordKind, "recordKind");
    Objects.requireNonNull(recordId, "recordId");
    Objects.requireNonNull(deletedByDeviceId, "deletedByDeviceId");
    Objects.requireNonNull(deletedAt, "deletedAt");
  }
}
