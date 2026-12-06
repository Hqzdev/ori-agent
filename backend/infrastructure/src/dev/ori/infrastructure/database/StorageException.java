// Тип сбоя хранилища раннего API. Различает конфликт ограничений, некорректные сохранённые данные и
// ошибку SQL или соединения.

package dev.ori.infrastructure.database;

public final class StorageException extends RuntimeException {
  public enum Kind {
    CONSTRAINT,
    CORRUPT_DATA,
    CONNECTION
  }

  private final Kind kind;

  // Создаёт `StorageException` с указанными значениями `kind`, `cause`.
  public StorageException(Kind kind, Throwable cause) {
    super("Storage failure: " + kind, cause);
    this.kind = kind;
  }

  // Возвращает `kind` для `StorageException`.
  public Kind kind() {
    return kind;
  }
}
