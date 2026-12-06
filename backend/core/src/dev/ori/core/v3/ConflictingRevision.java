// Хранит полученную версию, которую нельзя применить автоматически из-за конфликта.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record ConflictingRevision(
    RecordMetadata metadata,
    String recordKind,
    UUID recordId,
    long baseVersion,
    UUID originDeviceId,
    String payloadJSON,
    boolean resolved) {
  // Проверяет обязательные поля и неотрицательные значения перед созданием записи.
  public ConflictingRevision {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(recordKind, "recordKind");
    Objects.requireNonNull(recordId, "recordId");
    if (baseVersion < 0) throw new IllegalArgumentException("baseVersion must be nonnegative");
    Objects.requireNonNull(originDeviceId, "originDeviceId");
    Objects.requireNonNull(payloadJSON, "payloadJSON");
  }
}
