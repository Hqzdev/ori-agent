// Перечисляет состояния ранней сессии агента от подготовки до завершения или остановки.

package dev.ori.core.agent;

public enum AgentSessionStatus {
  CREATED,
  RUNNING,
  WAITING_FOR_USER,
  PAUSED,
  COMPLETED,
  FAILED,
  CANCELLED
}
