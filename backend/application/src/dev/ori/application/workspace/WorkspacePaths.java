// Проверяет и сопоставляет пути проекта. Прикладные операции используют общие правила нормализации,
// чтобы одинаково трактовать доступные области.

package dev.ori.application.workspace;

import java.nio.file.*;

/** Одинаковые правила путей для плана, Mote и фактического обращения к файлам. */
public final class WorkspacePaths {
  // Создаёт `WorkspacePaths` с исходными настройками.
  private WorkspacePaths() {}

  // Проверяет, входит ли `path` в этот набор.
  public static boolean containsGitMetadata(Path path) {
    for (Path part : path) if (part.toString().equalsIgnoreCase(".git")) return true;
    return false;
  }

  // Проверяет условие `isSafeRelative` для `value`.
  public static boolean isSafeRelative(String value) {
    if (value == null || value.isBlank()) return false;
    try {
      Path path = Path.of(value);
      if (path.isAbsolute() || path.startsWith("..") || containsGitMetadata(path)) return false;
      return value.equals(".") || path.normalize().toString().equals(value);
    } catch (InvalidPathException failure) {
      return false;
    }
  }
}
