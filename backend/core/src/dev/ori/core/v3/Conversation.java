// Хранит настройки разговора и при наличии указывает сообщение, от которого началась ветка.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record Conversation(
    RecordMetadata metadata,
    UUID agentId,
    String title,
    boolean mobileOwned,
    boolean pinned,
    boolean archived,
    ConversationKind kind,
    UUID parentConversationId,
    UUID parentMessageId) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public Conversation {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(title, "title");
  }

  // Создаёт обычный разговор для клиентов, которые ещё не передают связь с веткой.
  public Conversation(
      RecordMetadata metadata,
      UUID agentId,
      String title,
      boolean mobileOwned,
      boolean pinned,
      boolean archived,
      ConversationKind kind) {
    this(metadata, agentId, title, mobileOwned, pinned, archived, kind, null, null);
  }
}
