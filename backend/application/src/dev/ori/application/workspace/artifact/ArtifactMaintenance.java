// Обслуживает физическое хранилище артефактов. Сопоставляет сохранённые данные с записями workspace
// и очищает неиспользуемое содержимое.

package dev.ori.application.workspace.artifact;

import dev.ori.application.ports.*;
import dev.ori.application.ports.ArtifactStore;
import dev.ori.application.ports.WorkspaceStore;
import java.time.*;
import java.util.concurrent.*;

/** Удаляет только старые blobs без ссылок, сохраняя результаты других проектов. */
public final class ArtifactMaintenance implements AutoCloseable {
  private final WorkspaceStore store;
  private final ArtifactStore artifacts;
  private final Clock clock;
  private final ScheduledExecutorService executor =
      Executors.newSingleThreadScheduledExecutor(
          Thread.ofPlatform().name("ori-artifact-cleanup").factory());

  // Создаёт `ArtifactMaintenance` с переданными зависимостями для выполнения его операций.
  public ArtifactMaintenance(WorkspaceStore store, ArtifactStore artifacts, Clock clock) {
    this.store = store;
    this.artifacts = artifacts;
    this.clock = clock;
  }

  // Запускает работу `ArtifactMaintenance`.
  public void start() {
    executor.scheduleWithFixedDelay(this::cleanup, 1, 1, TimeUnit.HOURS);
  }

  // Выполняет действие `cleanup` в `ArtifactMaintenance`.
  public void cleanup() {
    try {
      var referenced = store.transact(WorkspaceStore.Transaction::referencedArtifacts);
      artifacts.removeUnused(referenced, clock.instant().minus(Duration.ofDays(1)));
    } catch (RuntimeException failure) {
      System.getLogger(ArtifactMaintenance.class.getName())
          .log(System.Logger.Level.WARNING, "Не удалось очистить неиспользуемые артефакты");
    }
  }

  // Закрывает работу `ArtifactMaintenance`.
  public void close() {
    executor.shutdownNow();
  }
}
