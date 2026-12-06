// Реализует WorkspaceStore для локального Java v2. Управляет подключениями, запуском миграций,
// транзакциями и целостностью записи SQLite.

package dev.ori.infrastructure.workspace.database;

import dev.ori.application.ports.*;
import dev.ori.application.ports.JsonCodec;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.WorkspaceFailure;
import java.nio.file.Path;
import java.sql.*;
import java.time.Clock;
import java.util.function.Function;

public final class SqliteWorkspaceStore implements WorkspaceStore {
  private final String url;
  private final JsonCodec codec;
  private final Clock clock;

  // Создаёт `SqliteWorkspaceStore` с переданными зависимостями для выполнения его операций.
  public SqliteWorkspaceStore(Path database, JsonCodec codec, Clock clock) {
    this.url = "jdbc:sqlite:" + database.toAbsolutePath();
    this.codec = codec;
    this.clock = clock;
    try (var c = connect()) {
      WorkspaceMigrations.apply(c, database.toAbsolutePath());
    } catch (SQLException e) {
      throw unavailable(e);
    }
  }

  // Подключает рабочее пространство.
  private Connection connect() throws SQLException {
    var c = DriverManager.getConnection(url);
    try (var s = c.createStatement()) {
      s.execute("PRAGMA foreign_keys=ON");
      s.execute("PRAGMA busy_timeout=5000");
      s.execute("PRAGMA journal_mode=WAL");
    }
    return c;
  }

  // Выполняет операции вместе, чтобы сохранить или откатить их одной транзакцией.
  public <T> T transact(Function<Transaction, T> operation) {
    try (var c = connect();
        var s = c.createStatement()) {
      s.execute("BEGIN IMMEDIATE");
      try {
        T value = operation.apply(new WorkspaceTransaction(c, codec, clock));
        s.execute("COMMIT");
        return value;
      } catch (RuntimeException | Error e) {
        s.execute("ROLLBACK");
        throw e;
      }
    } catch (SQLException e) {
      throw unavailable(e);
    }
  }

  // Определяет результат `unavailable` по `e`.
  static WorkspaceFailure unavailable(SQLException e) {
    return new WorkspaceFailure(
        e.getErrorCode() == 19 ? 409 : 503,
        e.getErrorCode() == 19 ? "conflict" : "storage_unavailable",
        "Хранилище недоступно или запись конфликтует");
  }
}
