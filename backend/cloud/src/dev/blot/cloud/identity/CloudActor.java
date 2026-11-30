// Тип участника проверенного облачного запроса. Передаёт идентификаторы владельца, workspace,
// сессии и устройства между транспортом и сервисами.

package dev.blot.cloud.identity;

import java.util.UUID;

public record CloudActor(
    UUID ownerID, UUID workspaceID, UUID sessionID, UUID deviceID, boolean bootstrapAllowed) {}
