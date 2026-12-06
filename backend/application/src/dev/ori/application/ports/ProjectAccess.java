// Порт выбора и разрешения доступа к каталогам проекта. Позволяет учитывать ограничения платформы и
// повторно открывать ранее выбранный каталог.

package dev.ori.application.ports;

import java.nio.file.Path;

/** Системный доступ к папке не заменяет проверки владельца и области задачи. */
public interface ProjectAccess {
  // Проверяет право выполнить `authorize` с параметром `directory`.
  void authorize(Path directory);
}
