// Запись вызова инструмента v2. Связывает сессию и подготовленное действие с названием инструмента,
// результатом и ошибкой.

package dev.blot.core.workspace.execution;

import java.util.UUID;

public record ToolOperationData(
    UUID sessionId,
    UUID preparedActionId,
    String name,
    String status,
    Object result,
    String error) {}
