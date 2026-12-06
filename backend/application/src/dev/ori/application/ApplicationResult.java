// Типизированно возвращает данные сценария или прикладную ошибку. Через него фасад отделяет ответы
// сценариев от HTTP-формата.

package dev.ori.application;

import java.util.Objects;

public sealed interface ApplicationResult<T>
    permits ApplicationResult.Success, ApplicationResult.Failure {

  record Success<T>(T value) implements ApplicationResult<T> {
    // Создаёт `Success` из `value`.
    public Success {
      Objects.requireNonNull(value, "value");
    }
  }

  record Failure<T>(ApplicationError error) implements ApplicationResult<T> {
    // Создаёт `Failure` из `error`.
    public Failure {
      Objects.requireNonNull(error, "error");
    }
  }

  // Определяет результат `success` по `value`.
  static <T> ApplicationResult<T> success(T value) {
    return new Success<>(value);
  }

  // Возвращает описание сбоя по `error`.
  static <T> ApplicationResult<T> failure(ApplicationError error) {
    return new Failure<>(error);
  }
}
