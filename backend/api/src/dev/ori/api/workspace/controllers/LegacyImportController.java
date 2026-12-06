// Выдаёт владельцу список проектов, доступных для переноса из старого формата. Выполнение импорта
// относится к прикладному сервису.

package dev.ori.api.workspace.controllers;

import dev.ori.api.workspace.transport.RequestActor;
import dev.ori.application.ports.*;
import dev.ori.application.ports.WorkspaceStore;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
public final class LegacyImportController {
  private final WorkspaceStore store;
  private final RequestActor actors;

  // Создаёт `LegacyImportController` с переданными зависимостями для выполнения его операций.
  public LegacyImportController(WorkspaceStore store, RequestActor actors) {
    this.store = store;
    this.actors = actors;
  }

  // Отвечает данными на запрос `/v2/legacy/projects`.
  @GetMapping("/v2/legacy/projects")
  public Object projects(@RequestParam(defaultValue = "0") int offset, HttpServletRequest request) {
    actors.require(request);
    actors.requireLocal(request);
    if (offset < 0)
      throw dev.ori.application.workspace.WorkspaceFailure.invalid("Неверная страница");
    return store.transact(tx -> tx.unclaimedProjects(offset, 100));
  }
}
