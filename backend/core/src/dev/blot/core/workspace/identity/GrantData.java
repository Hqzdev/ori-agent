// Выданное разрешение v2. Связывает утверждённый отпечаток действия со сроком, количеством
// использований и выдавшим решение пользователем.

package dev.blot.core.workspace.identity;

import java.util.UUID;

public record GrantData(
    UUID preparedActionId,
    String actionHash,
    java.time.Instant expiresAt,
    int usesRemaining,
    UUID grantedBy,
    boolean revoked) {}
