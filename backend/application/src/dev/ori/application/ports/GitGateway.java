// Порт доступа к Git. Определяет операции чтения репозитория, применения изменений, работы с
// изолированными каталогами и удалённым репозиторием.

package dev.ori.application.ports;

import java.nio.file.Path;
import java.util.UUID;

public interface GitGateway {
  record Repository(
      String baseSha, String defaultBranch, boolean dirty, String parentSha, String message) {
    // Передаёт параметры основному конструктору `Repository`, подставляя значения этой перегрузки.
    public Repository(String base, String branch, boolean dirty) {
      this(base, branch, dirty, null, null);
    }
  }

  record Remote(String defaultBranch, java.util.List<String> pushUrls) {}

  // Возвращает удалённый источник по `workspace`.
  Remote remote(Path workspace, String name);

  // Определяет результат `remoteHead` по `workspace`, `name`.
  String remoteHead(Path workspace, String name, String fullRef);

  // Возвращает сведения о переданном `root`.
  Repository inspect(Path root);

  // Создаёт рабочее пространство.
  Path createWorkspace(Path repository, UUID run, UUID session);

  // Возвращает снимок состояния по `workspace`.
  String snapshot(Path workspace);

  // Обрабатывает `integrate` с данными `workspace`, `patch`.
  void integrate(Path workspace, String patch);

  // Возвращает коммит по `workspace`.
  String commit(Path workspace, String expectedBase, String expectedSnapshotHash, String message);

  // Отправляет рабочее пространство.
  String push(Path workspace, String remote, String refspec, String expectedCommit);
}
