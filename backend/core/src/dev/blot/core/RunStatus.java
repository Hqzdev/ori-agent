// Перечисляет состояния раннего запуска. Допустимые переходы между ними задаёт прикладной
// RunTransitions.

package dev.blot.core;

public enum RunStatus {
  DRAFT,
  PLANNING,
  RUNNING,
  WAITING,
  PAUSED,
  REVIEWING,
  COMPLETED,
  FAILED,
  CANCELLED,
  INTERRUPTED
}
