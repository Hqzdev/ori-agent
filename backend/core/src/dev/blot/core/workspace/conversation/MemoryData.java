// Содержимое записи памяти v2. Сохраняет область, источник факта и статус.

package dev.blot.core.workspace.conversation;

import java.util.UUID;

public record MemoryData(
    String scope, UUID scopeId, String content, UUID sourceId, String status) {}
