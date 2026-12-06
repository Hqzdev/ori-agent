// Одна позиция истории диалога v2. Хранит роль, текст, порядковый номер, связь с генерацией и
// данные вызова функции при наличии.

package dev.ori.core.workspace.conversation;

import java.util.UUID;

public record MessageData(
    String role,
    String content,
    long ordinal,
    UUID generationId,
    String functionName,
    String functionStateId,
    Object functionCall) {
  // Передаёт параметры основному конструктору `MessageData`, подставляя значения этой перегрузки.
  public MessageData(
      String role, String content, long ordinal, UUID generationId, String name, String state) {
    this(role, content, ordinal, generationId, name, state, null);
  }
}
