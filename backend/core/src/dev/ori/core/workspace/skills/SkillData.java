// Описание навыка v2 с именем, инструкцией, ролями и признаком активности.

package dev.ori.core.workspace.skills;

public record SkillData(
    String name, String instruction, java.util.List<String> roles, boolean enabled) {
  // Собирает исходные данные для `SkillData`, включая `name`, `instruction`, `roles`.
  public SkillData {
    roles = roles == null ? null : java.util.List.copyOf(roles);
  }
}
