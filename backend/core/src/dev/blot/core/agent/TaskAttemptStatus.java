// Перечисляет состояния ранней попытки. Используется при хранении, проверке и завершении попытки.

package dev.blot.core.agent;

public enum TaskAttemptStatus {
  RUNNING,
  SUBMITTED,
  IN_REVIEW,
  CHANGES_REQUESTED,
  ACCEPTED,
  FAILED,
  CANCELLED
}
