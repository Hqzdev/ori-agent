// Связывает задачу v2 с выбранной сессией и ролью. Сохраняет основание назначения.

package dev.blot.core.workspace.agent;

import java.util.UUID;

public record AssignmentData(UUID taskId, UUID sessionId, String role, String reason) {}
