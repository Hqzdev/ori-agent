// Запись подготовленного действия v2. Связывает точные параметры и их отпечаток с задачей, текущей
// базой Git и статусом подтверждения.

package dev.blot.core.workspace.execution;

import java.util.UUID;

public record PreparedActionData(
    String capability,
    UUID sessionId,
    UUID taskId,
    String baseSha,
    java.util.Map<String, Object> arguments,
    String hash,
    String status) {}
