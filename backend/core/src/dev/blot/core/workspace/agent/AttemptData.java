// Фиксирует номер и состояние попытки v2, сессию и исходную ревизию Git. При появлении результата
// или ошибки хранит соответствующие сведения.

package dev.blot.core.workspace.agent;

import java.util.UUID;

public record AttemptData(
    UUID sessionId, int number, String baseSha, String status, UUID artifactId, String error) {}
