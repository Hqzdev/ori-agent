// Определяет операции хранения v3, которые сценарии могут объединять в транзакцию одного владельца.

package dev.ori.application.ports;

import java.util.*;
import java.util.function.Function;

/** Separate v3 history: no implicit conversion or deletion of v2 data. */
public interface V3Store {
  // Возвращает `owners` для `V3Store`.
  Set<UUID> owners();

  // Выполняет операции вместе, чтобы сохранить или откатить их одной транзакцией.
  <T> T transact(UUID owner, Function<Transaction, T> operation);

  record Receipt(int schemaVersion, UUID commandId, UUID operationId, String state) {}

  record Accepted(String digest, Receipt receipt) {}

  record Record(String kind, UUID id, long version, Map<String, Object> value, boolean deleted) {}

  record Event(
      int schemaVersion,
      UUID eventId,
      long sequence,
      String kind,
      UUID recordId,
      long recordVersion,
      boolean deleted) {}

  record Page(long sequence, List<Record> records, String nextCursor) {}

  interface Transaction {
    // Возвращает квитанцию команды по `commandId`.
    Optional<Accepted> receipt(UUID commandId);

    // Фиксирует получение идентификатор команды.
    void accept(UUID commandId, String digest, Receipt receipt);

    // Ищет транзакцию.
    Optional<Record> find(String kind, UUID id);

    // Возвращает записи по `kind`.
    List<Record> records(String kind);

    // Записывает запись.
    void put(Record record);

    // Возвращает `sequence` для `Transaction`.
    long sequence();

    // Возвращает снимок состояния по `cursor`.
    Page snapshot(String cursor, int limit);

    // Возвращает события по `after`.
    List<Event> events(long after, int limit);
  }
}
