// Назначает шаг агенту и хранит зависимости, которые нужно завершить до его начала.

package dev.ori.core.v3;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Assignment(
    RecordMetadata metadata,
    ExecutionContext execution,
    UUID stepId,
    UUID agentId,
    AssignmentState state,
    List<UUID> dependencyIds) {
  // Проверяет входные значения и копирует списки, чтобы запись оставалась неизменяемой.
  public Assignment {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(execution, "execution");
    Objects.requireNonNull(stepId, "stepId");
    Objects.requireNonNull(agentId, "agentId");
    Objects.requireNonNull(state, "state");
    Objects.requireNonNull(dependencyIds, "dependencyIds");
    dependencyIds = List.copyOf(dependencyIds);
  }
}
