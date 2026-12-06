// Хранит имя установленного навыка и ссылку на версию, используемую для новых запусков.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record Skill(RecordMetadata metadata, String name, UUID activeRevisionId, boolean archived) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public Skill {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(activeRevisionId, "activeRevisionId");
  }
}
