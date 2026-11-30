// Порт выбора и разрешения доступа к каталогам проекта. Позволяет учитывать ограничения платформы и
// повторно открывать ранее выбранный каталог.

package dev.blot.application.ports;

import java.nio.file.Path;

/** Системный доступ к папке не заменяет проверки владельца и области задачи. */
public interface ProjectAccess {
  void authorize(Path directory);
}
