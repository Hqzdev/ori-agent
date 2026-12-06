// Сводка сжатой истории v2. Указывает диалог, границу исходных сообщений, использованную память и
// актуальность.

package dev.ori.core.workspace.conversation;

import java.util.UUID;

public record SummaryData(
    UUID conversationId,
    long throughOrdinal,
    String content,
    java.util.List<UUID> memoryIds,
    boolean valid) {
  // Собирает исходные данные для `SummaryData`, включая `conversationId`, `throughOrdinal`,
  // `content`.
  public SummaryData {
    memoryIds = memoryIds == null ? null : java.util.List.copyOf(memoryIds);
  }
}
