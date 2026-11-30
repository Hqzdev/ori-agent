// Порт очистки внешних каталогов, созданных для работы с проектом. Адаптер возвращает результат
// очистки, который прикладной сервис может записать.

package dev.blot.application.ports;

import java.nio.file.Path;
import java.util.UUID;

public interface WorkspaceCleaner {
  void removeRun(Path repository, UUID runId);
}
