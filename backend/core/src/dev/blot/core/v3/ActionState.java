// Описывает подготовку и выполнение действия. UNKNOWN требует сверки с внешней системой.

package dev.blot.core.v3;

public enum ActionState {
  PREPARED,
  WAITING_APPROVAL,
  APPROVED,
  RUNNING,
  SUCCEEDED,
  FAILED,
  DENIED,
  EXPIRED,
  UNKNOWN
}
