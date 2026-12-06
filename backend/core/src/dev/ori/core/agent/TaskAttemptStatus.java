// Перечисляет состояния ранней попытки. Используется при хранении, проверке и завершении попытки.

package dev.ori.core.agent;

public enum TaskAttemptStatus {
  RUNNING,
  SUBMITTED,
  IN_REVIEW,
  CHANGES_REQUESTED,
  ACCEPTED,
  FAILED,
  CANCELLED
}
