// Преобразует исключения облака в HTTP-статус и машинный код. Централизует ответы на некорректные
// запросы и неожиданные сбои.

package dev.ori.cloud.web;

import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.cloud.CloudFailure;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public final class CloudErrors {
  public record Error(String code) {}

  // Определяет результат `cloud` по `failure`.
  @ExceptionHandler(CloudFailure.class)
  public ResponseEntity<Error> cloud(CloudFailure failure) {
    return ResponseEntity.status(failure.status()).body(new Error(failure.code()));
  }

  // Возвращает провайдера по `failure`.
  @ExceptionHandler(WorkspaceFailure.class)
  public ResponseEntity<Error> provider(WorkspaceFailure failure) {
    return ResponseEntity.status(failure.status()).body(new Error(failure.code()));
  }

  // Возвращает входные данные по `failure`.
  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
    IllegalArgumentException.class
  })
  public ResponseEntity<Error> input(Exception failure) {
    return ResponseEntity.badRequest().body(new Error("invalid_request"));
  }

  // Определяет результат `unexpected` по `failure`.
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Error> unexpected(Exception failure) {
    return ResponseEntity.internalServerError().body(new Error("service_unavailable"));
  }
}
