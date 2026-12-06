// Порт запуска команд и переноса данных рабочего каталога в среду исполнения. Описывает результат
// процесса и взаимодействие с гостевой средой.

package dev.ori.application.ports;

import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;

public interface ProcessGateway {
  record Result(int exitCode, String output, boolean truncated) {}

  // Запускает рабочее пространство.
  Result run(
      Path workspace,
      List<String> allowedPaths,
      String program,
      List<String> arguments,
      int timeoutSeconds,
      BooleanSupplier cancelled);
}
