// Запись одноразовой проверки v2. Хранит назначение, отпечаток кода, время истечения, возможность
// повторной отправки и число попыток.

package dev.blot.core.workspace.identity;

import java.time.Instant;
import java.util.UUID;

public record ChallengeData(
    UUID accountId,
    String purpose,
    String codeHash,
    Instant expiresAt,
    Instant resendAt,
    int attempts,
    boolean used) {}
