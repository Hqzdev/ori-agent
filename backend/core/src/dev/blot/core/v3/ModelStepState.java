// Описывает состояние шага модели, в том числе ожидание результата инструментов.

package dev.blot.core.v3;

public enum ModelStepState {
  PREPARED,
  RUNNING,
  WAITING_TOOLS,
  COMPLETED,
  INTERRUPTED,
  CANCELED,
  FAILED
}
