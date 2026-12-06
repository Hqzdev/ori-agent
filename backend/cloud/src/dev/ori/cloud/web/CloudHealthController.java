// Предоставляет простой маршрут проверки доступности Java-облака. Его может опрашивать клиент или
// система мониторинга.

package dev.ori.cloud.web;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public final class CloudHealthController {
  // Отвечает данными на запрос `/v1/health`.
  @GetMapping("/v1/health")
  public Map<String, String> health() {
    return Map.of("status", "ok", "service", "ori-cloud", "protocol", "apple-v1");
  }
}
