// Хранит краткую историю разговора и список записей, уже включённых в неё.

package dev.ori.core.v3;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record ContextSummary(
    RecordMetadata metadata,
    UUID conversationId,
    String content,
    List<UUID> sourceIds,
    boolean valid) {
  // Проверяет входные значения и копирует списки, чтобы запись оставалась неизменяемой.
  public ContextSummary {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(conversationId, "conversationId");
    Objects.requireNonNull(content, "content");
    Objects.requireNonNull(sourceIds, "sourceIds");
    sourceIds = List.copyOf(sourceIds);
  }
}
