// Описывает доставку и обработку сообщения от сохранения до окончательного результата.

package dev.blot.core.v3;

public enum DeliveryState {
  SAVED,
  DELIVERED,
  ACCEPTED,
  RUNNING,
  COMPLETED,
  FAILED,
  CANCELED,
  WAITING_CONNECTION,
  INTERRUPTED
}
