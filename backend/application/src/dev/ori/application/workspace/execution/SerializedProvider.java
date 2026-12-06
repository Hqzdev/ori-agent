// Ставит модельные запросы в очередь по группе конкуренции и фиксирует состояние каждого запроса.
// Восстанавливает записи очереди после перезапуска.

package dev.ori.application.workspace.execution;

import dev.ori.application.ports.*;
import dev.ori.application.ports.ProviderGateway;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.Records;
import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.core.workspace.*;
import dev.ori.core.workspace.Entity;
import dev.ori.core.workspace.EntityKind;
import dev.ori.core.workspace.execution.ModelRequestData;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

/** Одна FIFO очередь генерации на доступ. Положение каждого запроса видно в базе. */
public final class SerializedProvider implements ProviderGateway {
  private final ProviderGateway provider;
  private final WorkspaceStore store;
  private final Records records;
  private final Map<String, Semaphore> queues = new ConcurrentHashMap<>();

  // Создаёт `SerializedProvider` с переданными зависимостями для выполнения его операций.
  public SerializedProvider(ProviderGateway provider, WorkspaceStore store, Records records) {
    this.provider = provider;
    this.store = store;
    this.records = records;
  }

  // Генерирует запрос.
  public Reply generate(Request request, Consumer<String> output, BooleanSupplier cancelled) {
    var pending =
        store.transact(
            tx ->
                records.create(
                    tx,
                    EntityKind.MODEL_REQUEST,
                    request.ownerId(),
                    request.projectId(),
                    request.sessionId(),
                    new ModelRequestData(
                        request.model(),
                        request.purpose(),
                        0,
                        "QUEUED",
                        request.runId(),
                        request.sessionId(),
                        null,
                        null,
                        null)));
    Semaphore queue = null;
    boolean acquired = false;
    try {
      String credential = provider.concurrencyKey(request.ownerId());
      queue = queues.computeIfAbsent(credential, id -> new Semaphore(1, true));
      while (!(acquired = queue.tryAcquire(200, TimeUnit.MILLISECONDS)))
        if (cancelled.getAsBoolean()) throw stopped();
      if (cancelled.getAsBoolean()) throw stopped();
      change(pending, "RUNNING", null, null);
      var reply = provider.generate(request, output, cancelled);
      change(pending, "COMPLETED", reply, null);
      return reply;
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      change(pending, "CANCELLED", null, "cancelled");
      throw stopped();
    } catch (WorkspaceFailure failure) {
      change(
          pending,
          failure.code().equals("cancelled") ? "CANCELLED" : "FAILED",
          null,
          failure.code());
      throw failure;
    } catch (RuntimeException failure) {
      change(pending, "FAILED", null, "internal");
      throw failure;
    } finally {
      if (acquired) queue.release();
    }
  }

  // Восстанавливает результат операции `recover`.
  public void recover() {
    while (store.transact(
        tx -> {
          var interrupted =
              tx.states(
                  EntityKind.MODEL_REQUEST,
                  ModelRequestData.class,
                  List.of("QUEUED", "RUNNING"),
                  1000);
          for (var entry : interrupted) {
            var data = entry.data();
            records.change(
                tx,
                EntityKind.MODEL_REQUEST,
                entry,
                new ModelRequestData(
                    data.model(),
                    data.purpose(),
                    data.priority(),
                    "INTERRUPTED",
                    data.runId(),
                    data.sessionId(),
                    data.inputTokens(),
                    data.outputTokens(),
                    "host_restarted"));
          }
          return !interrupted.isEmpty();
        })) {}
  }

  // Меняет запрос.
  private void change(Entity<ModelRequestData> request, String status, Reply reply, String error) {
    store.transact(
        tx -> {
          var current =
              Records.require(
                  tx,
                  EntityKind.MODEL_REQUEST,
                  request.ownerId(),
                  request.id(),
                  ModelRequestData.class);
          var data = current.data();
          records.change(
              tx,
              EntityKind.MODEL_REQUEST,
              current,
              new ModelRequestData(
                  data.model(),
                  data.purpose(),
                  data.priority(),
                  status,
                  data.runId(),
                  data.sessionId(),
                  reply == null ? null : reply.inputTokens(),
                  reply == null ? null : reply.outputTokens(),
                  error));
          return null;
        });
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

  // Возвращает `stopped` для `SerializedProvider`.
  private WorkspaceFailure stopped() {
    return new WorkspaceFailure(409, "cancelled", "Ожидание модели отменено");
  }
}
