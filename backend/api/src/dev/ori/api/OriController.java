// Обслуживает служебные проверки локального сервера. /health подтверждает, что процесс отвечает, а
// /ready проверяет готовность хранилища.

package dev.ori.api;

import dev.ori.application.ports.WorkspaceStore;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public final class OriController {
  private final WorkspaceStore store;

  // Создаёт `OriController` с переданными зависимостями для выполнения его операций.
  public OriController(WorkspaceStore store) {
    this.store = store;
  }

  // Возвращает статус доступности запущенного локального сервера.
  @GetMapping("/health")
  public Object health() {
    return Map.of("status", "UP");
  }

  // Проверяет готовность локального сервера принимать рабочие запросы.
  @GetMapping("/ready")
  public Object ready() {
    store.transact(tx -> null);
    return Map.of("status", "UP", "schemaVersion", 2);
  }
}
