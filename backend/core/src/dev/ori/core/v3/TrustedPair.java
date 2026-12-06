// Хранит заявку на доверие между телефоном и компьютером и срок её подтверждения.

package dev.ori.core.v3;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TrustedPair(
    RecordMetadata metadata,
    UUID desktopDeviceId,
    UUID phoneDeviceId,
    String verificationCode,
    Instant expiresAt,
    TrustState state) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public TrustedPair {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(desktopDeviceId, "desktopDeviceId");
    Objects.requireNonNull(phoneDeviceId, "phoneDeviceId");
    Objects.requireNonNull(verificationCode, "verificationCode");
    Objects.requireNonNull(expiresAt, "expiresAt");
    Objects.requireNonNull(state, "state");
  }
}
