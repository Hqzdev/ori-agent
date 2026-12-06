// Выдаёт статистику workspace через HTTP. Получает текущего пользователя и передаёт параметры
// выборки прикладному сервису статистики.

package dev.ori.api.workspace.controllers;

import dev.ori.api.workspace.transport.RequestActor;
import dev.ori.application.workspace.statistics.StatisticsService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
public final class StatisticsController {
  private final StatisticsService statistics;
  private final RequestActor actors;

  // Создаёт `StatisticsController` с переданными зависимостями для выполнения его операций.
  public StatisticsController(StatisticsService statistics, RequestActor actors) {
    this.statistics = statistics;
    this.actors = actors;
  }

  // Отвечает данными на запрос `/v2/statistics`.
  @GetMapping("/v2/statistics")
  public StatisticsService.Statistics read(
      @RequestParam(required = false) UUID projectId, HttpServletRequest request) {
    return statistics.read(actors.require(request), projectId);
  }
}
