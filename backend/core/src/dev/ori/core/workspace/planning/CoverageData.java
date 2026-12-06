// Связывает одно требование v2 с ключами шагов плана. Используется при проверке того, что план
// покрывает требования.

package dev.ori.core.workspace.planning;

public record CoverageData(String requirementKey, java.util.List<String> taskKeys) {
  // Создаёт `CoverageData` с указанными значениями `requirementKey`, `taskKeys`.
  public CoverageData {
    taskKeys = taskKeys == null ? null : java.util.List.copyOf(taskKeys);
  }
}
