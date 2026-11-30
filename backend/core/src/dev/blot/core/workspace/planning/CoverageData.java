// Связывает одно требование v2 с ключами шагов плана. Используется при проверке того, что план
// покрывает требования.

package dev.blot.core.workspace.planning;

public record CoverageData(String requirementKey, java.util.List<String> taskKeys) {
  public CoverageData {
    taskKeys = taskKeys == null ? null : java.util.List.copyOf(taskKeys);
  }
}
