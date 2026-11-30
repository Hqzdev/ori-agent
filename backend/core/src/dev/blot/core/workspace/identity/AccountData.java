// Внутренние данные локального аккаунта v2. Хранят почту, хеш пароля, статус подтверждения и
// отображаемое имя.

package dev.blot.core.workspace.identity;

public record AccountData(
    String email, String passwordHash, boolean verified, String displayName) {}
