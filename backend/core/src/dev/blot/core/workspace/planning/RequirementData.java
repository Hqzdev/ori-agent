// Одно формализованное требование пользователя v2. Ключ связывает текст требования со списком
// покрывающих шагов.

package dev.blot.core.workspace.planning;

public record RequirementData(String key, String content) {}
