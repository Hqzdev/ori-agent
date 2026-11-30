// Отражает, принято ли назначение исполнителем, завершено или заменено.

package dev.blot.core.v3;

public enum AssignmentState {
  ASSIGNED,
  ACTIVE,
  COMPLETED,
  REPLACED,
  CANCELED
}
