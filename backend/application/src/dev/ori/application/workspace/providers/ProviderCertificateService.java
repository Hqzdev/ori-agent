// Проверяет и сохраняет выбранный сертификат провайдера. Сопоставляет подтверждаемый сертификат с
// его отпечатком и использует хранилище секретов.

package dev.ori.application.workspace.providers;

import dev.ori.application.ports.*;
import dev.ori.application.ports.CertificateInspector;
import dev.ori.application.ports.SecretStore;
import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.core.workspace.identity.Actor;
import java.util.List;

public final class ProviderCertificateService {
  private final SecretStore secrets;
  private final CertificateInspector inspector;

  // Создаёт `ProviderCertificateService` с переданными зависимостями для выполнения его операций.
  public ProviderCertificateService(SecretStore secrets, CertificateInspector inspector) {
    this.secrets = secrets;
    this.inspector = inspector;
  }

  // Читает данные сертификата и возвращает сведения, которые нужны для проверки.
  public List<CertificateInspector.CertificateInfo> inspect(Actor actor, String pem) {
    requireLocal(actor);
    return inspector.inspect(pem);
  }

  // Сохраняет сертификат.
  public List<CertificateInspector.CertificateInfo> save(Actor actor, String pem) {
    var certificates = inspect(actor, pem);
    secrets.put("provider.ca." + actor.accountId(), pem);
    return certificates;
  }

  // Преобразует входные данные в результат `current`.
  public List<CertificateInspector.CertificateInfo> current(Actor actor) {
    requireLocal(actor);
    return secrets
        .get("provider.ca." + actor.accountId())
        .map(inspector::inspect)
        .orElse(List.of());
  }

  // Возвращает обязательное значение `requireLocal` по `actor` или сообщает об ошибке.
  private void requireLocal(Actor actor) {
    if (!actor.local() || actor.deviceId() != null)
      throw new WorkspaceFailure(403, "local_required", "Выберите сертификат на Mac");
  }
}
