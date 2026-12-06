// Даёт клиенту прочитать состояние доверия к сертификату провайдера, проверить PEM и подтвердить
// сохранение сертификата. Проверку и установку выполняет сервис провайдера.

package dev.ori.api.workspace.security;

import dev.ori.api.workspace.transport.RequestActor;
import dev.ori.application.workspace.providers.ProviderCertificateService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
public final class ProviderCertificateController {
  private final RequestActor actors;
  private final ProviderCertificateService certificates;

  // Создаёт `ProviderCertificateController` с переданными зависимостями для выполнения его
  // операций.
  public ProviderCertificateController(
      RequestActor actors, ProviderCertificateService certificates) {
    this.actors = actors;
    this.certificates = certificates;
  }

  record Certificate(String pem) {}

  // Отвечает данными на запрос `/v2/provider/certificate`.
  @GetMapping("/v2/provider/certificate")
  public Object current(HttpServletRequest request) {
    return certificates.current(actors.require(request));
  }

  // Читает данные сертификата и возвращает сведения, которые нужны для проверки.
  @PostMapping("/v2/provider/certificate/inspect")
  public Object inspect(@RequestBody Certificate body, HttpServletRequest request) {
    return certificates.inspect(actors.require(request), body.pem());
  }

  // Обновляет данные по запросу `/v2/provider/certificate`.
  @PutMapping("/v2/provider/certificate")
  public Object save(@RequestBody Certificate body, HttpServletRequest request) {
    return certificates.save(actors.require(request), body.pem());
  }
}
