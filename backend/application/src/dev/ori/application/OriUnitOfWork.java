// Определяет транзакционную границу ранних сценариев. Объединяет работу с проектами, запусками,
// спецификациями, задачами и журналом событий.

package dev.ori.application;

import dev.ori.core.Project;
import dev.ori.core.Run;
import dev.ori.core.SpecificationRevision;
import dev.ori.core.Task;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Transaction boundary for application state and its durable event outbox. Implementations must
 * provide isolation that prevents lost updates and duplicate revision numbers. All repository
 * writes and appended events commit together; an exception from the operation rolls everything
 * back. Event delivery happens after commit, never from inside the transaction.
 */
public interface OriUnitOfWork {

  /** Executes one application operation with atomic state and outbox persistence. */
  // Выполняет операции вместе, чтобы сохранить или откатить их одной транзакцией.
  <T> T transact(Function<Transaction, T> operation);

  interface Transaction {
    // Возвращает проекты.
    ProjectRepository projects();

    // Возвращает запуски.
    RunRepository runs();

    // Возвращает `specifications` для `Transaction`.
    SpecificationRevisionRepository specifications();

    // Возвращает задачи.
    TaskRepository tasks();

    /** Appends to a durable outbox; delivery happens only after this transaction commits. */
    // Дописывает событие.
    void appendEvent(ApplicationEvent event);
  }

  interface ProjectRepository {
    // Ищет данные для `findById` с учётом `projectId`.
    Optional<Project> findById(UUID projectId);

    // Сохраняет проект.
    void save(Project project);
  }

  interface RunRepository {
    // Ищет данные для `findById` с учётом `runId`.
    Optional<Run> findById(UUID runId);

    // Сохраняет запуск.
    void save(Run run);
  }

  interface SpecificationRevisionRepository {
    // Ищет данные для `findByRunId` с учётом `runId`.
    List<SpecificationRevision> findByRunId(UUID runId);

    // Сохраняет версию.
    void save(SpecificationRevision revision);
  }

  interface TaskRepository {
    // Ищет данные для `findById` с учётом `taskId`.
    Optional<Task> findById(UUID taskId);

    // Ищет данные для `findByRunId` с учётом `runId`.
    List<Task> findByRunId(UUID runId);

    // Сохраняет задачу.
    void save(Task task);
  }
}
