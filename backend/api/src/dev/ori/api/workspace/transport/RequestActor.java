// Извлекает токен из HTTP-запроса и получает проверенного участника через сервис сессий. Также
// передаёт сведения о локальности запроса.

package dev.ori.api.workspace.transport;

import dev.ori.api.workspace.security.TlsConfiguration;
import dev.ori.application.workspace.*;
import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.application.workspace.conversation.SessionService;
import dev.ori.core.workspace.identity.Actor;
import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import org.springframework.stereotype.Component;

@Component
public final class RequestActor {
  private final SessionService sessions;
  private final org.springframework.beans.factory.ObjectProvider<TlsConfiguration.BleConnector> ble;

  // Создаёт `RequestActor` с переданными зависимостями для выполнения его операций.
  public RequestActor(
      SessionService sessions,
      org.springframework.beans.factory.ObjectProvider<TlsConfiguration.BleConnector> ble) {
    this.ble = ble;
    this.sessions = sessions;
  }

  // Получает обязательное значение `request` или сообщает об ошибке.
  public Actor require(HttpServletRequest request) {
    return sessions.authenticate(token(request), local(request));
  }

  // Возвращает токен по `request`.
  public String token(HttpServletRequest request) {
    String value = request.getHeader("Authorization");
    if (value == null || !value.startsWith("Bearer "))
      throw new WorkspaceFailure(401, "unauthenticated", "Войдите в аккаунт");
    return value.substring(7);
  }

  // Проверяет условие `local` для `request`.
  public boolean local(HttpServletRequest request) {
    try {
      return InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress()
          && (ble.getIfAvailable() == null
              || request.getLocalPort() != ble.getIfAvailable().port());
    } catch (java.net.UnknownHostException e) {
      return false;
    }
  }

  // Возвращает обязательное значение `requireLocal` по `request` или сообщает об ошибке.
  public void requireLocal(HttpServletRequest request) {
    if (!local(request))
      throw new WorkspaceFailure(403, "local_required", "Действие доступно только на Mac");
  }
}
