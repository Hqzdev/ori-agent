// Связывает отдельную попытку агента с шагом и критериями приёмки.

package dev.ori.core.v3;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record TaskAttempt(
    RecordMetadata metadata,
    ExecutionContext execution,
    UUID stepId,
    UUID agentId,
    AttemptState state,
    List<String> criteria) {
  // Проверяет входные значения и копирует списки, чтобы запись оставалась неизменяемой.
  public TaskAttempt {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(execution, "execution");
    Objects.requireNonNull(stepId, "stepId");
    Objects.requireNonNull(agentId, "agentId");
    Objects.requireNonNull(state, "state");
    Objects.requireNonNull(criteria, "criteria");
    criteria = List.copyOf(criteria);
  }
}
