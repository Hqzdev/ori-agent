// Запускает Spring Boot для локального Java-бэкенда и включает конфигурацию приложения. Это точка
// входа для JAR ori-backend.jar.

package dev.ori.api;

import dev.ori.infrastructure.workspace.configuration.DotenvFile;
import java.nio.file.Path;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OriServer {
  // Запускает сценарий `OriServer` из точки входа.
  public static void main(String[] args) {
    var application = new SpringApplication(OriServer.class);
    String file = System.getenv("BLOT_ENV_FILE");
    if ("1".equals(System.getenv("BLOT_ENV_STDIN"))) {
      application.setDefaultProperties(new DotenvFile().readEncoded(System.in));
    } else if (file != null && !file.isBlank()) {
      // Значения доступны уже при настройке логов; окружение и аргументы имеют приоритет.
      application.setDefaultProperties(new DotenvFile().read(Path.of(file)));
    }
    application.run(args);
  }
}
