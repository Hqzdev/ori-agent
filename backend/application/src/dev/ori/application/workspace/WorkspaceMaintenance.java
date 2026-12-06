// Запускает периодическое обслуживание локального workspace. Собирает фоновые операции очистки,
// обслуживания и восстановления состояния в одном координирующем месте.

package dev.ori.application.workspace;

import dev.ori.application.ports.*;
import dev.ori.application.ports.WorkspaceCleaner;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.core.workspace.*;
import dev.ori.core.workspace.EntityKind;
import dev.ori.core.workspace.projects.WorkspaceCleanupData;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

/** Файловая очистка выполняется после фиксации удаления, вне транзакции SQLite. */
public final class WorkspaceMaintenance implements AutoCloseable {
  private final WorkspaceStore store;
  private final WorkspaceCleaner cleaner;
  private final Records records;
  private final ScheduledExecutorService executor =
      Executors.newSingleThreadScheduledExecutor(
          Thread.ofPlatform().name("ori-workspace-cleanup").factory());

  // Создаёт `WorkspaceMaintenance` с переданными зависимостями для выполнения его операций.
  public WorkspaceMaintenance(WorkspaceStore store, WorkspaceCleaner cleaner, Records records) {
    this.store = store;
    this.cleaner = cleaner;
    this.records = records;
  }

  // Запускает работу `WorkspaceMaintenance`.
  public void start() {
    // До запуска планировщика в новом JVM прежних подготовок уже нет.
    store.transact(
        tx -> {
          for (var job :
              tx.states(
                  EntityKind.WORKSPACE_CLEANUP,
                  WorkspaceCleanupData.class,
                  List.of("PREPARING"),
                  10000)) tx.delete(EntityKind.WORKSPACE_CLEANUP, job.ownerId(), job.id());
          return null;
        });
    executor.scheduleWithFixedDelay(this::cleanup, 0, 1, TimeUnit.MINUTES);
  }

  // Выполняет действие `cleanup` в `WorkspaceMaintenance`.
  public synchronized void cleanup() {
    try {
      var jobs =
          store.transact(
              tx ->
                  tx.states(
                      EntityKind.WORKSPACE_CLEANUP,
                      WorkspaceCleanupData.class,
                      List.of("QUEUED", "RETRY"),
                      1000));
      for (var job : jobs) {
        if (Thread.currentThread().isInterrupted()) return;
        try {
          var data = job.data();
          cleaner.removeRun(Path.of(data.repositoryPath()), data.runId());
          store.transact(
              tx -> {
                tx.delete(EntityKind.WORKSPACE_CLEANUP, job.ownerId(), job.id());
                tx.event(
                    job.ownerId(),
                    null,
                    "workspace.removed",
                    Map.of("projectId", data.projectId(), "runId", data.runId()));
                return null;
              });
        } catch (RuntimeException failure) {
          store.transact(
              tx -> {
                var current =
                    Records.require(
                        tx,
                        EntityKind.WORKSPACE_CLEANUP,
                        job.ownerId(),
                        job.id(),
                        WorkspaceCleanupData.class);
                var data = current.data();
                records.change(
                    tx,
                    EntityKind.WORKSPACE_CLEANUP,
                    current,
                    new WorkspaceCleanupData(
                        data.projectId(),
                        data.runId(),
                        data.repositoryPath(),
                        "RETRY",
                        "Не удалось удалить рабочую область; повторим после восстановления доступа"));
                return null;
              });
        }
      }
    } catch (RuntimeException failure) {
      System.getLogger(WorkspaceMaintenance.class.getName())
          .log(
              System.Logger.Level.WARNING, "Не удалось выполнить очередь очистки рабочих областей");
    }
  }

  // Закрывает работу `WorkspaceMaintenance`.
  public void close() {
    executor.shutdownNow();
  }
}
