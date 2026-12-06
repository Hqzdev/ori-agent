// Хранит текущие настройки агента и ссылку на активную версию его конфигурации.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record AgentProfile(
    RecordMetadata metadata,
    String name,
    String roleId,
    String avatarShape,
    String avatarColor,
    String instructions,
    String modelId,
    AccessMode accessMode,
    UUID configurationId) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public AgentProfile {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(roleId, "roleId");
    Objects.requireNonNull(avatarShape, "avatarShape");
    Objects.requireNonNull(avatarColor, "avatarColor");
    Objects.requireNonNull(instructions, "instructions");
    Objects.requireNonNull(modelId, "modelId");
    Objects.requireNonNull(accessMode, "accessMode");
  }
}
