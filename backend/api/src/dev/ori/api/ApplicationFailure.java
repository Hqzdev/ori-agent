// Переносит типизированную ошибку раннего прикладного API через границу исключений. Сохраняет
// ApplicationError, чтобы обработчик смог выбрать статус и тело ответа.

package dev.ori.api;

import dev.ori.application.ApplicationError;

final class ApplicationFailure extends RuntimeException {
  private final ApplicationError error;

  // Создаёт `ApplicationFailure` из `error`.
  ApplicationFailure(ApplicationError error) {
    this.error = error;
  }

  // Возвращает пояснение ошибки.
  ApplicationError error() {
    return error;
  }
}
