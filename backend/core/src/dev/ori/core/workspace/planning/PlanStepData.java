// Один предлагаемый шаг плана v2. Задаёт ключ, название, критерии, зависимости, роль и пути
// проекта.

package dev.ori.core.workspace.planning;

public record PlanStepData(
    String key,
    String title,
    java.util.List<String> criteria,
    java.util.List<String> dependencies,
    String role,
    java.util.List<String> paths) {
  // Собирает исходные данные для `PlanStepData`, включая `key`, `title`, `criteria`.
  public PlanStepData {
    criteria = criteria == null ? null : java.util.List.copyOf(criteria);
    dependencies = dependencies == null ? null : java.util.List.copyOf(dependencies);
    paths = paths == null ? null : java.util.List.copyOf(paths);
  }
}
