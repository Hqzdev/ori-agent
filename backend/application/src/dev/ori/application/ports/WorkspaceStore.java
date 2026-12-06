// Порт транзакционного хранилища v2. Задаёт доступ к записям и их версиям, событиям после курсора,
// экспортным снимкам и квитанциям команд.

package dev.ori.application.ports;

import dev.ori.core.workspace.*;
import dev.ori.core.workspace.Entity;
import dev.ori.core.workspace.EntityKind;
import dev.ori.core.workspace.conversation.MessageData;
import dev.ori.core.workspace.conversation.SummaryData;
import dev.ori.core.workspace.identity.AuthSessionData;
import java.util.*;
import java.util.function.Function;

/** Короткая транзакция для записей, квитанций и журнала событий. */
public interface WorkspaceStore {
  // Выполняет операции вместе, чтобы сохранить или откатить их одной транзакцией.
  <T> T transact(Function<Transaction, T> operation);

  interface Transaction {
    // Ищет транзакцию.
    <T> Optional<Entity<T>> find(EntityKind kind, UUID owner, UUID id, Class<T> type);

    // Перечисляет транзакцию.
    <T> List<Entity<T>> list(
        EntityKind kind, UUID owner, UUID project, UUID parent, Class<T> type, int limit);

    // Возвращает страницу по `kind`.
    <T> List<Entity<T>> page(
        EntityKind kind,
        UUID owner,
        UUID project,
        UUID parent,
        Class<T> type,
        int limit,
        int offset);

    // Определяет результат `after` по `kind`, `owner`.
    <T> List<Entity<T>> after(
        EntityKind kind,
        UUID owner,
        UUID project,
        UUID parent,
        Class<T> type,
        int limit,
        java.time.Instant createdAt,
        UUID id);

    // Возвращает сеанс входа по `hash`.
    Optional<Entity<AuthSessionData>> authSession(String hash);

    // Определяет результат `states` по `kind`, `type`.
    <T> List<Entity<T>> states(EntityKind kind, Class<T> type, List<String> states, int limit);

    // Определяет результат `all` по `kind`, `owner`.
    default <T> List<Entity<T>> all(
        EntityKind kind, UUID owner, UUID project, UUID parent, Class<T> type) {
      var result = new ArrayList<Entity<T>>();
      int offset = 0;
      while (true) {
        var values = page(kind, owner, project, parent, type, 1000, offset);
        result.addAll(values);
        if (values.size() < 1000) return List.copyOf(result);
        offset += values.size();
      }
    }

    // Возвращает историю по `owner`.
    List<Entity<MessageData>> history(UUID owner, UUID conversation, long afterOrdinal, int limit);

    // Определяет результат `nextOrdinal` по `owner`, `conversation`.
    long nextOrdinal(UUID owner, UUID conversation);

    // Определяет результат `latestToolCall` по `owner`, `conversation`.
    Optional<Entity<MessageData>> latestToolCall(UUID owner, UUID conversation);

    // Определяет результат `latestSummary` по `owner`, `conversation`.
    Optional<Entity<SummaryData>> latestSummary(UUID owner, UUID conversation);

    // Определяет результат `scan` по `kind`, `type`.
    <T> List<Entity<T>> scan(EntityKind kind, Class<T> type, int limit);

    // Обрабатывает `insert` с данными `kind`, `entity`.
    <T> void insert(EntityKind kind, Entity<T> entity);

    // Обновляет транзакцию.
    <T> void update(EntityKind kind, Entity<T> entity, long expectedVersion);

    // Удаляет транзакцию.
    void delete(EntityKind kind, UUID owner, UUID id);

    // Обрабатывает `event` с данными `owner`, `project`.
    void event(UUID owner, UUID project, String type, Object payload);

    // Возвращает команду по `owner`.
    Optional<CommandReceipt> command(UUID owner, UUID commandId);

    // Обрабатывает `command` с данными `owner`, `receipt`.
    void command(UUID owner, CommandReceipt receipt);

    // Возвращает события по `owner`.
    List<StoredEvent> events(UUID owner, long after, int limit);

    // Определяет результат `watermark` по `owner`.
    long watermark(UUID owner);

    // Возвращает `referencedArtifacts` для `Transaction`.
    Set<String> referencedArtifacts();

    // Возвращает `projectPaths` для `Transaction`.
    Set<String> projectPaths();

    // Определяет результат `unclaimedProjects` по `offset`, `limit`.
    List<LegacyProject> unclaimedProjects(int offset, int limit);

    // Определяет результат `legacyArchive` по `project`.
    String legacyArchive(UUID project);

    // Запрашивает право на данные для `claimLegacy` с учётом `sourceProject`.
    void claimLegacy(UUID sourceProject, UUID owner, UUID project);

    // Определяет результат `reservedBudgets` по `type`, `limit`.
    <T> List<Entity<T>> reservedBudgets(Class<T> type, int limit);

    // Ищет память.
    List<UUID> searchMemory(
        UUID owner, UUID project, UUID session, UUID task, String query, int limit);
  }

  record LegacyProject(UUID id, String name, String repositoryPath) {}

  record CommandReceipt(
      UUID commandId, String hash, String decision, UUID operationId, Object result) {}

  record StoredEvent(
      long seq,
      UUID eventId,
      UUID ownerId,
      UUID projectId,
      String type,
      String occurredAt,
      Object payload) {}
}
