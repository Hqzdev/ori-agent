// Связывает проект с путём к его репозиторию для локальной работы.

package dev.ori.core.v3;

import java.util.Objects;

public record Project(RecordMetadata metadata, String name, String repositoryPath) {
  // Проверяет наличие обязательных данных перед созданием записи.
  public Project {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(repositoryPath, "repositoryPath");
  }
}
