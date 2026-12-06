// Метаданные диалога v2. Определяют заголовок, режим, связь с запуском, архивирование и версию
// требований.

package dev.ori.core.workspace.conversation;

import java.util.UUID;

public record ConversationData(
    String title, String mode, UUID runId, boolean archived, long requirementsVersion) {
  // Передаёт параметры основному конструктору `ConversationData`, подставляя значения этой
  // перегрузки.
  public ConversationData(String title, String mode, UUID runId, boolean archived) {
    this(title, mode, runId, archived, 0);
  }

  // Определяет результат `forRequirements` по `revision`.
  public ConversationData forRequirements(long revision) {
    return new ConversationData(title, mode, runId, archived, revision);
  }
}
