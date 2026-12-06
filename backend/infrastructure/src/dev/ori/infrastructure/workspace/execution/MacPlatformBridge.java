// Связывает Java-процесс с платформенным адаптером macOS через служебный канал ввода-вывода.
// Используется для операций Keychain, каталогов и среды исполнения.

package dev.ori.infrastructure.workspace.execution;

import dev.ori.application.ports.JsonCodec;
import dev.ori.application.workspace.WorkspaceFailure;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Унаследованные anonymous pipes доступны только запущенному приложением backend. */
public final class MacPlatformBridge {
  private final JsonCodec json;
  private final boolean enabled;
  private final BufferedReader input;

  // Создаёт `MacPlatformBridge` с переданными зависимостями для выполнения его операций.
  public MacPlatformBridge(JsonCodec json, boolean enabled) {
    this.json = json;
    this.enabled = enabled;
    input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
  }

  // Запрашивает данные для `request` с учётом `method`.
  public synchronized Object request(String method, Map<String, Object> arguments) {
    if (!enabled)
      throw new WorkspaceFailure(
          503, "platform_unavailable", "Запустите backend из приложения Mac");
    String id = UUID.randomUUID().toString();
    try {
      System.out.println(json.write(Map.of("id", id, "method", method, "arguments", arguments)));
      System.out.flush();
      String line = input.readLine();
      if (line == null || line.length() > 1_048_576) throw new IOException("Platform disconnected");
      Map<?, ?> response = json.read(line, Map.class);
      if (!id.equals(response.get("id")) || !Boolean.TRUE.equals(response.get("ok")))
        throw new IOException("Platform request failed");
      return response.get("value");
    } catch (IOException | IllegalArgumentException e) {
      throw new WorkspaceFailure(503, "platform_unavailable", "Системный компонент Mac недоступен");
    }
  }
}
