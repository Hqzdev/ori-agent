// Хранит профиль аккаунта и признак подтверждения адреса электронной почты.

package dev.ori.core.v3;

import java.util.Objects;

public record Account(RecordMetadata metadata, String email, String name, boolean emailVerified) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public Account {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(email, "email");
    Objects.requireNonNull(name, "name");
  }
}
