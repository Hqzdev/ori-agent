// Фасад ранних сценариев для проектов, запусков, ревизий спецификации и задач. Принимает
// типизированные команды и делегирует профильным классам.

package dev.ori.application;

import dev.ori.core.Project;
import dev.ori.core.Run;
import dev.ori.core.RunStatus;
import dev.ori.core.SpecificationRevision;
import dev.ori.core.Task;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Public application boundary delegating each aggregate workflow to its focused use cases. */
public final class OriApplicationService {
  private final ProjectUseCases projects;
  private final RunUseCases runs;
  private final SpecificationUseCases specifications;
  private final TaskUseCases tasks;

  // Создаёт `OriApplicationService` с переданными зависимостями для выполнения его операций.
  public OriApplicationService(OriUnitOfWork unitOfWork, Clock clock, Supplier<UUID> idGenerator) {
    UseCaseSupport support = new UseCaseSupport(unitOfWork, clock, idGenerator);
    this.projects = new ProjectUseCases(support);
    this.runs = new RunUseCases(support);
    this.specifications = new SpecificationUseCases(support);
    this.tasks = new TaskUseCases(support);
  }

  // Создаёт проект.
  public ApplicationResult<Project> createProject(CreateProject command) {
    return projects.create(command);
  }

  // Возвращает проект.
  public ApplicationResult<Project> getProject(UUID projectId) {
    return projects.get(projectId);
  }

  // Создаёт запуск.
  public ApplicationResult<Run> createRun(CreateRun command) {
    return runs.create(command);
  }

  // Возвращает запуск.
  public ApplicationResult<Run> getRun(UUID runId) {
    return runs.get(runId);
  }

  // Меняет данные для `changeRunStatus` с учётом `command`.
  public ApplicationResult<Run> changeRunStatus(ChangeRunStatus command) {
    return runs.changeStatus(command);
  }

  // Возвращает данные для `getSpecificationHistory` с учётом `runId`.
  public ApplicationResult<List<SpecificationRevision>> getSpecificationHistory(UUID runId) {
    return specifications.history(runId);
  }

  // Добавляет данные для `addSpecificationRevision` с учётом `command`.
  public ApplicationResult<SpecificationRevision> addSpecificationRevision(
      AddSpecificationRevision command) {
    return specifications.add(command);
  }

  // Возвращает задачи.
  public ApplicationResult<List<Task>> getTasks(UUID runId) {
    return tasks.list(runId);
  }

  // Создаёт задачу.
  public ApplicationResult<Task> createTask(CreateTask command) {
    return tasks.create(command);
  }

  public record CreateProject(String name, Path repositoryPath) {}

  public record CreateRun(UUID projectId, String goal) {}

  public record ChangeRunStatus(UUID runId, long expectedVersion, RunStatus status) {}

  public record AddSpecificationRevision(UUID runId, String content) {}

  public record CreateTask(
      UUID projectId,
      UUID runId,
      String title,
      List<String> acceptanceCriteria,
      Set<UUID> dependencyIds) {}
}
