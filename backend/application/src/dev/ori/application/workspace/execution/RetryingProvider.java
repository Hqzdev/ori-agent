// Повторяет подходящие временные ошибки провайдера и прерывает повторы при отмене. Учитывает, успел
// ли провайдер начать выдачу результата.

package dev.ori.application.workspace.execution;

import dev.ori.application.ports.ProviderGateway;
import dev.ori.application.workspace.WorkspaceFailure;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.*;

/** Повторяем только явный временный отказ до начала ответа, максимум три попытки. */
public final class RetryingProvider implements ProviderGateway {
  private final ProviderGateway provider;

  // Создаёт `RetryingProvider` с переданными зависимостями для выполнения его операций.
  public RetryingProvider(ProviderGateway provider) {
    this.provider = provider;
  }

  // Генерирует запрос.
  public Reply generate(Request request, Consumer<String> output, BooleanSupplier cancelled) {
    var streamed = new AtomicBoolean();
    return retry(
        () ->
            provider.generate(
                request,
                part -> {
                  streamed.set(true);
                  output.accept(part);
                },
                cancelled),
        () -> !streamed.get(),
        cancelled);
  }

  // Возвращает ключ для операций, которым нельзя выполняться одновременно.
  public String concurrencyKey(UUID owner) {
    return provider.concurrencyKey(owner);
  }

  // Возвращает доступные модели по `owner`.
  public List<String> models(UUID owner) {
    return retry(
        () -> provider.models(owner), () -> true, () -> Thread.currentThread().isInterrupted());
  }

  // Подсчитывает токены для переданных данных.
  public long countTokens(UUID owner, String model, String text) {
    return retry(
        () -> provider.countTokens(owner, model, text),
        () -> true,
        () -> Thread.currentThread().isInterrupted());
  }

  // Повторяет данные для `retry` с учётом `call`.
  private <T> T retry(Supplier<T> call, BooleanSupplier mayRetry, BooleanSupplier cancelled) {
    for (int attempt = 0; attempt < 3; attempt++) {
      if (cancelled.getAsBoolean()) throw new WorkspaceFailure(409, "cancelled", "Запрос отменён");
      try {
        return call.get();
      } catch (WorkspaceFailure failure) {
        if (attempt == 2
            || !mayRetry.getAsBoolean()
            || !Set.of("provider_temporary", "provider_rate_limit").contains(failure.code()))
          throw failure;
        int delay = attempt == 0 ? 5 : 15;
        for (int tick = 0; tick < delay; tick++) {
          if (cancelled.getAsBoolean())
            throw new WorkspaceFailure(409, "cancelled", "Ожидание повтора отменено");
          try {
            Thread.sleep(100);
          } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new WorkspaceFailure(409, "cancelled", "Ожидание повтора отменено");
          }
        }
      }
    }
    throw new IllegalStateException("Unreachable retry state");
  }
}
