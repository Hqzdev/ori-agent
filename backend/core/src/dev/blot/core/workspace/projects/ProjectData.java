// Метаданные проекта Java v2. Хранит имя, расположение репозитория, базовую ревизию и ветку Git,
// признак архивирования.

package dev.blot.core.workspace.projects;

public record ProjectData(
    String name, String repositoryPath, String baseSha, String defaultBranch, boolean archived) {}
