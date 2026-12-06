// Оборачивает модельный вызов учётом бюджета. Резервирует стоимость запроса и проводит расход по
// данным ответа или фиксирует состояние сбоя.

package dev.ori.application.workspace.billing;

import dev.ori.application.ports.ProviderGateway;
import dev.ori.application.workspace.providers.ProviderSettingsService;
import java.util.*;
import java.util.function.*;

/** Каждый вызов, включая сжатие истории, учитывается в бюджете. */
public final class BudgetedProvider implements ProviderGateway {
  private final ProviderGateway provider;
  private final BudgetService budgets;
  private final ProviderSettingsService settings;
  private final dev.ori.application.ports.JsonCodec json;

  // Создаёт `BudgetedProvider` с переданными зависимостями для выполнения его операций.
  public BudgetedProvider(
      ProviderGateway provider,
      BudgetService budgets,
      ProviderSettingsService settings,
      dev.ori.application.ports.JsonCodec json) {
    this.provider = provider;
    this.budgets = budgets;
    this.settings = settings;
    this.json = json;
  }

  // Генерирует запрос.
  public Reply generate(Request request, Consumer<String> text, BooleanSupplier cancelled) {
    long reserve =
        countTokens(
                request.ownerId(),
                request.model(),
                json.write(
                    Map.of("messages", request.messages(), "functions", request.functions())))
            + request.maxOutputTokens()
            + 4096;
    var id =
        budgets.reserve(
            request,
            reserve,
            settings.forSession(request.ownerId(), request.sessionId()).runTokenBudget());
    Long actual = null;
    try {
      var reply = provider.generate(request, text, cancelled);
      if (reply.inputTokens() != null && reply.outputTokens() != null)
        actual = reply.inputTokens() + reply.outputTokens();
      return reply;
    } finally {
      budgets.settle(request.ownerId(), id, actual);
    }
  }

  // Возвращает ключ для операций, которым нельзя выполняться одновременно.
  public String concurrencyKey(UUID owner) {
    return provider.concurrencyKey(owner);
  }

  // Возвращает доступные модели по `owner`.
  public List<String> models(UUID owner) {
    return provider.models(owner);
  }

  // Подсчитывает токены для переданных данных.
  public long countTokens(UUID owner, String model, String text) {
    return provider.countTokens(owner, model, text);
  }
}
