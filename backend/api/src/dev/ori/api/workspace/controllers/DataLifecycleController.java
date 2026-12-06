// Выдаёт экспорт проекта, диагностическую сводку, содержимое артефакта и сведения о сопряжении. На
// чтении проверяет текущую сессию и владельца данных.

package dev.ori.api.workspace.controllers;

import dev.ori.api.workspace.transport.RequestActor;
import dev.ori.application.ports.*;
import dev.ori.application.ports.ArtifactStore;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.*;
import dev.ori.application.workspace.Records;
import dev.ori.application.workspace.data.DataLifecycleService;
import dev.ori.core.workspace.*;
import dev.ori.core.workspace.EntityKind;
import dev.ori.core.workspace.artifact.ArtifactData;
import dev.ori.core.workspace.identity.PairingData;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
public final class DataLifecycleController {
  private final DataLifecycleService service;
  private final RequestActor actor;
  private final WorkspaceStore store;
  private final ArtifactStore artifacts;

  // Создаёт `DataLifecycleController` с переданными зависимостями для выполнения его операций.
  public DataLifecycleController(
      DataLifecycleService service,
      RequestActor actor,
      WorkspaceStore store,
      ArtifactStore artifacts) {
    this.service = service;
    this.actor = actor;
    this.store = store;
    this.artifacts = artifacts;
  }

  // Отвечает данными на запрос `/v2/projects/{id}/export`.
  @GetMapping("/v2/projects/{id}/export")
  public Object export(@PathVariable UUID id, HttpServletRequest req) {
    return service.exportProject(actor.require(req), id);
  }

  // Отвечает данными на запрос `/v2/diagnostics`.
  @GetMapping("/v2/diagnostics")
  public Object diagnostics(HttpServletRequest req) {
    return service.diagnostics(actor.require(req));
  }

  // Отвечает данными на запрос `/v2/artifacts/{id}/content`.
  @GetMapping(value = "/v2/artifacts/{id}/content", produces = "application/octet-stream")
  public byte[] content(
      @PathVariable UUID id,
      @RequestParam(defaultValue = "0") int offset,
      @RequestParam(defaultValue = "262144") int length,
      HttpServletRequest req) {
    var a = actor.require(req);
    var e =
        store.transact(
            tx -> Records.require(tx, EntityKind.ARTIFACT, a.accountId(), id, ArtifactData.class));
    return artifacts.read(e.data().relativePath(), e.data().hash(), offset, length);
  }

  // Отвечает данными на запрос `/v2/devices/pairings`.
  @GetMapping("/v2/devices/pairings")
  public Object pairings(HttpServletRequest req) {
    var a = actor.require(req);
    actor.requireLocal(req);
    return store.transact(
        tx ->
            tx.list(EntityKind.PAIRING, a.accountId(), null, null, PairingData.class, 100).stream()
                .map(
                    e -> {
                      var d = e.data();
                      var value = new LinkedHashMap<String, Object>();
                      value.put("id", e.id());
                      value.put("version", e.version());
                      value.put("expiresAt", d.expiresAt());
                      value.put("deviceName", d.deviceName());
                      value.put("platform", d.platform());
                      value.put("deviceId", d.deviceId());
                      value.put("approved", d.approved());
                      value.put("claimed", d.claimed());
                      return value;
                    })
                .toList());
  }
}
