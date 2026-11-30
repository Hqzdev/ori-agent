// Хранит профиль аккаунта и признак подтверждения адреса электронной почты.

package dev.blot.core.v3;

import java.util.Objects;

public record Account(RecordMetadata metadata, String email, String name, boolean emailVerified) {
  public Account {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(email, "email");
    Objects.requireNonNull(name, "name");
  }
}
