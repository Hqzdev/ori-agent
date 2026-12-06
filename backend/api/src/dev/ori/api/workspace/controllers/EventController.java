// Передаёт клиенту события v2 по SSE после указанного курсора. Проверяет сессию на протяжении
// подписки и возвращает ошибку для позиции, с которой воспроизведение недоступно.

package dev.ori.api.workspace.controllers;

import dev.ori.api.workspace.transport.RequestActor;
import dev.ori.application.ports.*;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.*;
import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.application.workspace.conversation.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public final class EventController {
  private final WorkspaceStore store;
  private final RequestActor actor;
  private final SessionService sessions;

  // Создаёт `EventController` с переданными зависимостями для выполнения его операций.
  public EventController(WorkspaceStore store, RequestActor actor, SessionService sessions) {
    this.store = store;
    this.actor = actor;
    this.sessions = sessions;
  }

  // Отвечает данными на запрос `/v2/events`.
  @GetMapping(value = "/v2/events", produces = "text/event-stream")
  public SseEmitter events(@RequestParam(defaultValue = "0") long after, HttpServletRequest req) {
    var a = actor.require(req);
    String token = actor.token(req);
    boolean local = actor.local(req);
    var emitter = new SseEmitter(0L);
    var closed = new AtomicBoolean();
    if (after < 0 || after > store.transact(tx -> tx.watermark(a.accountId())))
      throw new WorkspaceFailure(409, "replay_unavailable", "Получите актуальный snapshot");
    emitter.onCompletion(() -> closed.set(true));
    emitter.onTimeout(() -> closed.set(true));
    emitter.onError(e -> closed.set(true));
    Thread.startVirtualThread(
        () -> {
          long cursor = after;
          long heartbeat = 0;
          try {
            while (!closed.get()) {
              sessions.authenticate(token, local);
              long current = cursor;
              var events = store.transact(tx -> tx.events(a.accountId(), current, 200));
              for (var e : events) {
                var data = new LinkedHashMap<String, Object>();
                data.put("schemaVersion", 2);
                data.put("seq", Long.toString(e.seq()));
                data.put("eventId", e.eventId());
                data.put("projectId", e.projectId());
                data.put("type", e.type());
                data.put("occurredAt", e.occurredAt());
                data.put("payload", e.payload());
                emitter.send(
                    SseEmitter.event().id(Long.toString(e.seq())).name("project").data(data));
                cursor = e.seq();
              }
              if (System.currentTimeMillis() - heartbeat > 15000) {
                emitter.send(SseEmitter.event().comment("keepalive"));
                heartbeat = System.currentTimeMillis();
              }
              Thread.sleep(300);
            }
            emitter.complete();
          } catch (Exception e) {
            emitter.completeWithError(e);
          }
        });
    return emitter;
  }
}
