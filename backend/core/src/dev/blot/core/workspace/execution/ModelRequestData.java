// Запись о модельном запросе v2. Хранит модель, назначение и приоритет запроса, статус, связи с
// запуском и сессией, расход и ошибку.

package dev.blot.core.workspace.execution;

import java.util.UUID;

public record ModelRequestData(
    String model,
    String purpose,
    int priority,
    String status,
    UUID runId,
    UUID sessionId,
    Long inputTokens,
    Long outputTokens,
    String error) {}
