// Показывает этап отдельной попытки, включая сдачу результата и возврат на доработку.

package dev.blot.core.v3;

public enum AttemptState {
  RUNNING,
  SUBMITTED,
  IN_REVIEW,
  CHANGES_REQUESTED,
  ACCEPTED,
  FAILED,
  CANCELED
}
