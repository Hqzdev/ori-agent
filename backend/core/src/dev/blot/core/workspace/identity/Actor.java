// Контекст проверенного участника v2. Передаёт прикладному сценарию идентификаторы аккаунта, сессии
// и устройства и признак локального запроса.

package dev.blot.core.workspace.identity;

import java.util.UUID;

/** Личность создаётся после проверки сессии, а не из тела команды. */
public record Actor(UUID accountId, UUID sessionId, UUID deviceId, boolean local) {}
