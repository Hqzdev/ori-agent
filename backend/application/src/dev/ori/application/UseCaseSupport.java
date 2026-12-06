// Общие проверки и создание событий для ранних сценариев. Используется классами проектов, запусков,
// задач и ревизий.

package dev.ori.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

final class UseCaseSupport {
  final OriUnitOfWork unitOfWork;
  final Clock clock;
  private final Supplier<UUID> idGenerator;

  // Создаёт `UseCaseSupport` с переданными зависимостями для выполнения его операций.
  UseCaseSupport(OriUnitOfWork unitOfWork, Clock clock, Supplier<UUID> idGenerator) {
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
  }

  // Возвращает `newId` для `UseCaseSupport`.
  UUID newId() {
    return Objects.requireNonNull(idGenerator.get(), "generated id");
  }

  // Возвращает событие по `projectId`.
  ApplicationEvent event(
      UUID projectId,
      UUID runId,
      UUID entityId,
      long entityVersion,
      Instant occurredAt,
      String type,
      Map<String, String> payload) {
    return new ApplicationEvent(
        newId(), projectId, runId, entityId, 1, entityVersion, occurredAt, type, payload);
  }

  // Определяет результат `invalid` по `field`, `reason`.
  static <T> ApplicationResult<T> invalid(String field, String reason) {
    return ApplicationResult.failure(new ApplicationError.Validation(field, reason));
  }
}
