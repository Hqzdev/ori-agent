// Связывает пользователя или агента с чатом и сохраняет признак удаления участника.

package dev.ori.core.v3;

import java.util.Objects;
import java.util.UUID;

public record ConversationParticipant(
    RecordMetadata metadata,
    UUID conversationId,
    UUID participantId,
    ParticipantKind kind,
    boolean removed) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public ConversationParticipant {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(conversationId, "conversationId");
    Objects.requireNonNull(participantId, "participantId");
    Objects.requireNonNull(kind, "kind");
  }
}
