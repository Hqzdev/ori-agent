// Управляет локальными настройками модели и провайдера. Выбирает действующую конфигурацию для
// сессии с учётом настроек установки.

package dev.ori.application.workspace.providers;

import dev.ori.application.ports.*;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.Records;
import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.core.workspace.*;
import dev.ori.core.workspace.Entity;
import dev.ori.core.workspace.EntityKind;
import dev.ori.core.workspace.agent.AgentConfigurationData;
import dev.ori.core.workspace.identity.Actor;
import dev.ori.core.workspace.provider.ProviderSettingsData;
import java.util.*;

public final class ProviderSettingsService {
  private final WorkspaceStore store;
  private final Records records;
  private final ProviderSettingsData defaults;

  // Передаёт параметры основному конструктору `ProviderSettingsService`, подставляя значения этой
  // перегрузки.
  public ProviderSettingsService(WorkspaceStore store, Records records) {
    this(store, records, null);
  }

  // Создаёт `ProviderSettingsService` с переданными зависимостями для выполнения его операций.
  public ProviderSettingsService(
      WorkspaceStore store, Records records, ProviderSettingsData defaults) {
    this.store = store;
    this.records = records;
    this.defaults = defaults;
    if (defaults != null) validate(defaults);
  }

  // Возвращает владельца.
  public ProviderSettingsData get(UUID owner) {
    return store.transact(tx -> get(tx, owner));
  }

  // Проверяет условие `managed`.
  public boolean managed() {
    return defaults != null;
  }

  // Возвращает настройки.
  public ProviderSettingsData get(WorkspaceStore.Transaction tx, UUID owner) {
    if (defaults != null) return defaults;
    return tx
        .list(EntityKind.PROVIDER_SETTINGS, owner, null, null, ProviderSettingsData.class, 1)
        .stream()
        .findFirst()
        .orElseThrow(
            () ->
                new WorkspaceFailure(
                    503,
                    "provider_unconfigured",
                    "Выберите модель и её проверенный лимит контекста"))
        .data();
  }

  // Сохраняет настройки.
  public Entity<ProviderSettingsData> save(
      WorkspaceStore.Transaction tx, Actor actor, ProviderSettingsData value, Long version) {
    if (defaults != null)
      throw new WorkspaceFailure(
          403, "configuration_managed", "Модель и лимиты задаёт владелец установки через .env");
    validate(value);
    var old =
        tx.list(
            EntityKind.PROVIDER_SETTINGS,
            actor.accountId(),
            null,
            null,
            ProviderSettingsData.class,
            1);
    if (old.isEmpty())
      return records.create(tx, EntityKind.PROVIDER_SETTINGS, actor.accountId(), null, null, value);
    Records.version(old.getFirst(), version);
    return records.change(tx, EntityKind.PROVIDER_SETTINGS, old.getFirst(), value);
  }

  // Проверяет входные данные по `value` и отклоняет неподходящие значения.
  public static void validate(ProviderSettingsData value) {
    if (value == null) throw WorkspaceFailure.invalid("Нужны настройки модели");
    Records.text(value.model(), "model", 100);
    if (value.contextTokens() < 8192
        || value.contextTokens() > 2_000_000
        || value.outputTokens() < 256
        || value.outputTokens() > value.contextTokens() / 4
        || value.runTokenBudget() < value.contextTokens())
      throw WorkspaceFailure.invalid("Неверные лимиты модели");
  }

  // Формирует сеанс из `owner`, `session`.
  public ProviderSettingsData forSession(UUID owner, UUID session) {
    if (session == null) return get(owner);
    return store.transact(
        tx ->
            tx
                .list(
                    EntityKind.AGENT_CONFIGURATION,
                    owner,
                    null,
                    session,
                    AgentConfigurationData.class,
                    1)
                .stream()
                .findFirst()
                .orElseThrow(
                    () ->
                        new WorkspaceFailure(
                            409,
                            "session_configuration_missing",
                            "Повторите задачу новым назначением"))
                .data()
                .settings());
  }
}
