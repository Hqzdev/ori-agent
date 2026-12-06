// Оборачивает SQL-операции на открытом соединении облачной транзакции. Предоставляет
// параметризованные запросы, обновления и чтение строк.

package dev.ori.cloud.storage;

import java.sql.*;
import java.util.*;

public final class CloudTransaction {
  @FunctionalInterface
  public interface Row<T> {
    // Читает результат.
    T read(ResultSet result) throws SQLException;
  }

  private final Connection connection;

  // Создаёт `CloudTransaction` из `connection`.
  CloudTransaction(Connection connection) {
    this.connection = connection;
  }

  // Выполняет параметризованное изменение данных и возвращает число затронутых строк.
  public int execute(String sql, Object... values) {
    try (var statement = connection.prepareStatement(sql)) {
      bind(statement, values);
      return statement.executeUpdate();
    } catch (SQLException failure) {
      throw CloudDatabase.failure(failure);
    }
  }

  // Привязывает параметры запроса и преобразует строки SQL в объекты в порядке выдачи.
  public <T> List<T> query(String sql, Row<T> row, Object... values) {
    try (var statement = connection.prepareStatement(sql)) {
      bind(statement, values);
      try (var result = statement.executeQuery()) {
        // Сохраняем строки в порядке результата SQL. Этот порядок важен для страниц журнала.
        var rows = new ArrayList<T>();
        while (result.next()) rows.add(row.read(result));
        return List.copyOf(rows);
      }
    } catch (SQLException failure) {
      throw CloudDatabase.failure(failure);
    }
  }

  // Возвращает первую строку запроса или отсутствие результата.
  public <T> Optional<T> one(String sql, Row<T> row, Object... values) {
    return query(sql, row, values).stream().findFirst();
  }

  // Передаёт параметры оператору JDBC, сохраняя различие типов и пустых значений.
  private void bind(PreparedStatement statement, Object[] values) throws SQLException {
    for (int i = 0; i < values.length; i++) {
      Object value = values[i];
      if (value instanceof UUID) value = value.toString();
      if (value instanceof java.time.Instant instant) value = instant.toEpochMilli();
      statement.setObject(i + 1, value);
    }
  }
}
