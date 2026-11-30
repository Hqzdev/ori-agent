// Отличает запуск автоматизации по расписанию от ручного запуска.

package dev.blot.core.v3;

public enum AutomationTrigger {
  SCHEDULED,
  MANUAL
}
