// Находит зарегистрированный обработчик команды v2 и выполняет его в транзакции с квитанцией.
// Повтор с тем же ID и содержимым возвращает сохранённую квитанцию.

package dev.ori.application.workspace.commands;

import dev.ori.application.ports.*;
import dev.ori.application.ports.JsonCodec;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.application.workspace.identity.TokenGenerator;
import dev.ori.core.workspace.*;
import dev.ori.core.workspace.Entity;
import dev.ori.core.workspace.identity.Actor;
import java.util.*;

/** Все пользовательские изменения проходят один журнал команд. */
public final class CommandDispatcher {
  public record Command(
      int schemaVersion,
      UUID commandId,
      String type,
      UUID projectId,
      Long expectedVersion,
      Map<String, Object> payload) {}

  @FunctionalInterface
  public interface Handler {
    // Выполняет данные для `execute` с учётом `tx`.
    Object execute(WorkspaceStore.Transaction tx, Actor actor, Command command);
  }

  /** Здесь допустимы чтение и проверки внешней системы; побочный эффект остаётся в Handler. */
  @FunctionalInterface
  public interface ReadPreparation {
    // Подготавливает данные для `prepare` с учётом `actor`.
    Handler prepare(Actor actor, Command command);
  }

  private final WorkspaceStore store;
  private final JsonCodec json;
  private final TokenGenerator tokens;
  // Ключ совпадает с полем type входной команды. Регистрация не может заменить ранее подключённый
  // обработчик.
  private final Map<String, ReadPreparation> handlers =
      new java.util.concurrent.ConcurrentHashMap<>();

  // Создаёт `CommandDispatcher` с переданными зависимостями для выполнения его операций.
  public CommandDispatcher(WorkspaceStore store, JsonCodec json, TokenGenerator tokens) {
    this.store = store;
    this.json = json;
    this.tokens = tokens;
  }

  // Регистрирует имя.
  public void register(String name, Handler handler) {
    registerPrepared(name, (actor, command) -> handler);
  }

  // Регистрирует данные для `registerPrepared` с учётом `name`.
  public void registerPrepared(String name, ReadPreparation preparation) {
    if (handlers.putIfAbsent(name, preparation) != null)
      throw new IllegalStateException("Повтор обработчика: " + name);
  }

  // Возвращает `types` для `CommandDispatcher`.
  public Set<String> types() {
    return Set.copyOf(handlers.keySet());
  }

  // Выполняет зарегистрированную команду и возвращает квитанцию, общую для повторных запросов.
  public WorkspaceStore.CommandReceipt execute(Actor actor, Command c) {
    if (c.schemaVersion() != 2)
      throw new WorkspaceFailure(409, "schema_incompatible", "Требуется контракт версии 2");
    if (c.commandId() == null || c.type() == null || c.payload() == null)
      throw WorkspaceFailure.invalid("Неверная команда");
    var handler = handlers.get(c.type());
    if (handler == null) throw WorkspaceFailure.invalid("Неизвестная команда");
    String hash = tokens.digest(json.write(c));
    var previous = store.transact(tx -> tx.command(actor.accountId(), c.commandId()));
    if (previous.isPresent()) {
      samePayload(previous.get(), hash);
      return previous.get();
    }
    Handler prepared = handler.prepare(actor, c);
    return store.transact(
        tx -> {
          // Между подготовкой и транзакцией другой запрос мог записать квитанцию для этой же
          // команды.
          var old = tx.command(actor.accountId(), c.commandId());
          if (old.isPresent()) {
            samePayload(old.get(), hash);
            return old.get();
          }
          Object result = prepared.execute(tx, actor, c);
          UUID operation = result instanceof Entity<?> e ? e.id() : c.commandId();
          var receipt =
              new WorkspaceStore.CommandReceipt(c.commandId(), hash, "accepted", operation, result);
          tx.command(actor.accountId(), receipt);
          return receipt;
        });
  }

  // Сверяет отпечаток команды с квитанцией, чтобы ID нельзя было использовать с другими
  // параметрами.
  private void samePayload(WorkspaceStore.CommandReceipt receipt, String hash) {
    if (!receipt.hash().equals(hash))
      throw new WorkspaceFailure(
          409, "duplicate_command_mismatch", "commandId уже использован для другой команды");
  }
}
