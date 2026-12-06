// Сообщение в ящике агента v2. Связывает отправителя, получателя, задачу и вызов инструмента и
// хранит признак обработки.

package dev.ori.core.workspace.conversation;

import java.util.UUID;

public record InboxData(
    UUID senderSessionId,
    UUID recipientSessionId,
    UUID taskId,
    String content,
    boolean processed,
    UUID invocationId) {
  // Передаёт параметры основному конструктору `InboxData`, подставляя значения этой перегрузки.
  public InboxData(UUID sender, UUID recipient, UUID task, String content, boolean processed) {
    this(sender, recipient, task, content, processed, null);
  }

  // Отмечает результат операции `markProcessed`.
  public InboxData markProcessed() {
    return new InboxData(senderSessionId, recipientSessionId, taskId, content, true, invocationId);
  }
}
