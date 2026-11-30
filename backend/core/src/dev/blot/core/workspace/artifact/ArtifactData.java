// Запись о результате v2 с отпечатком, типом и относительным путём. Связывает артефакт с базовой
// ревизией Git, автором и задачей.

package dev.blot.core.workspace.artifact;

import java.util.UUID;

public record ArtifactData(
    String hash,
    String mediaType,
    String relativePath,
    String baseSha,
    UUID authorSessionId,
    UUID taskId) {}
