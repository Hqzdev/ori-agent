// Запоминает порядковый номер, после которого устройство продолжит загрузку изменений.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record SyncCursor(RecordMetadata metadata, UUID deviceId, long sequence) {
  // Проверяет обязательные поля и неотрицательные значения перед созданием записи.
  public SyncCursor {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(deviceId, "deviceId");
    if (sequence < 0) throw new IllegalArgumentException("sequence must be nonnegative");
  }
}
