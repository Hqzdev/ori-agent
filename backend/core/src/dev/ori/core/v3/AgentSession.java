// Связывает состояние сеанса с агентом и версией настроек, использованной при запуске.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record AgentSession(
    RecordMetadata metadata,
    ExecutionContext execution,
    UUID agentId,
    UUID configurationId,
    UUID parentSessionId,
    SessionState state) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public AgentSession {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(execution, "execution");
    Objects.requireNonNull(agentId, "agentId");
    Objects.requireNonNull(configurationId, "configurationId");
    Objects.requireNonNull(state, "state");
  }
}
