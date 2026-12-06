// Привязывает упоминание агента к диапазону текста в единицах UTF-16.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record MessageMention(UUID agentId, long startUTF16, long lengthUTF16) {
  // Проверяет обязательные поля и неотрицательные значения перед созданием записи.
  public MessageMention {
    Objects.requireNonNull(agentId, "agentId");
    if (startUTF16 < 0) throw new IllegalArgumentException("startUTF16 must be nonnegative");
    if (lengthUTF16 < 0) throw new IllegalArgumentException("lengthUTF16 must be nonnegative");
  }
}
