// Хранит цель, план и состояние задачи вместе с данными о назначенном устройстве.

package dev.ori.core.v3;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Task(
    RecordMetadata metadata,
    ExecutionContext execution,
    UUID projectId,
    UUID conversationId,
    String goal,
    TaskState state,
    List<String> plan,
    UUID configurationId,
    UUID parentTaskId,
    UUID skillRevisionId,
    Long budgetTokenLimit,
    ExecutionMode executionMode,
    String authorizationJSON) {
  // Проверяет входные значения и копирует списки, чтобы запись оставалась неизменяемой.
  public Task {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(execution, "execution");
    Objects.requireNonNull(conversationId, "conversationId");
    Objects.requireNonNull(goal, "goal");
    Objects.requireNonNull(state, "state");
    Objects.requireNonNull(plan, "plan");
    plan = List.copyOf(plan);
    if (budgetTokenLimit != null && budgetTokenLimit < 0)
      throw new IllegalArgumentException("budgetTokenLimit must be nonnegative");
  }

  // Создаёт задачу из прежнего набора полей, когда данные о разрешении ещё не передавались.
  public Task(
      RecordMetadata metadata,
      ExecutionContext execution,
      UUID projectId,
      UUID conversationId,
      String goal,
      TaskState state,
      List<String> plan,
      UUID configurationId,
      UUID parentTaskId,
      UUID skillRevisionId,
      Long budgetTokenLimit,
      ExecutionMode executionMode) {
    this(
        metadata,
        execution,
        projectId,
        conversationId,
        goal,
        state,
        plan,
        configurationId,
        parentTaskId,
        skillRevisionId,
        budgetTokenLimit,
        executionMode,
        null);
  }
}
