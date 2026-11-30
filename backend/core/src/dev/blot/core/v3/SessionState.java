// Хранит состояние сессии агента для возобновления и завершения работы.

package dev.blot.core.v3;

public enum SessionState {
  CREATED,
  RUNNING,
  WAITING_USER,
  PAUSED,
  COMPLETED,
  FAILED,
  CANCELED
}
