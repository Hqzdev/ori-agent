// Перечисляет состояния раннего назначения роли на задачу. Хранится в AgentAssignment.

package dev.blot.core.agent;

public enum AssignmentStatus {
  ASSIGNED,
  ACTIVE,
  COMPLETED,
  REPLACED,
  CANCELLED
}
