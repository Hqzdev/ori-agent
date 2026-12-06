// Периодически вызывает очистку истёкших записей облачной синхронизации. Планирует удаление через
// сервисы relay, вложений и снимков.

package dev.ori.cloud.web;

import dev.ori.cloud.relay.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public final class CloudMaintenance {
  private final CloudRelay relay;
  private final CloudEncryptedBlobs blobs;
  private final CloudSnapshots snapshots;

  // Создаёт `CloudMaintenance` с указанными значениями `relay`, `blobs`, `snapshots`.
  public CloudMaintenance(CloudRelay relay, CloudEncryptedBlobs blobs, CloudSnapshots snapshots) {
    this.relay = relay;
    this.blobs = blobs;
    this.snapshots = snapshots;
  }

  // Выполняет действие `expireCiphertext` в `CloudMaintenance`.
  @Scheduled(fixedDelay = 3_600_000, initialDelay = 0)
  public void expireCiphertext() {
    relay.purgeExpired();
    blobs.purgeExpired();
    snapshots.purgeExpired();
  }
}
