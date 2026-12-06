// Хранит навыки локального workspace. Проверяет название, инструкцию и роли и обрабатывает удаление
// навыков.

package dev.ori.application.workspace.library;

import dev.ori.application.ports.*;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.Records;
import dev.ori.application.workspace.WorkspaceFailure;
import dev.ori.application.workspace.agent.RoleCatalog;
import dev.ori.core.workspace.*;
import dev.ori.core.workspace.Entity;
import dev.ori.core.workspace.EntityKind;
import dev.ori.core.workspace.identity.Actor;
import dev.ori.core.workspace.projects.ProjectData;
import dev.ori.core.workspace.skills.SkillData;
import java.util.*;

public final class LibraryService {
  private final Records records;
  private final RoleCatalog roles;

  // Создаёт `LibraryService` с указанными значениями `records`, `roles`.
  public LibraryService(Records records, RoleCatalog roles) {
    this.records = records;
    this.roles = roles;
  }

  // Сохраняет навык.
  public Entity<SkillData> saveSkill(
      WorkspaceStore.Transaction tx,
      Actor actor,
      UUID project,
      UUID id,
      Long version,
      SkillData data) {
    Records.text(data.name(), "name", 200);
    Records.text(data.instruction(), "instruction", 16000);
    if (data.roles() == null || data.roles().isEmpty() || !roles.roles().containsAll(data.roles()))
      throw WorkspaceFailure.invalid("Неверные роли навыка");
    if (project != null)
      Records.require(tx, EntityKind.PROJECT, actor.accountId(), project, ProjectData.class);
    if (id == null)
      return records.create(tx, EntityKind.SKILL, actor.accountId(), project, null, data);
    var old = Records.require(tx, EntityKind.SKILL, actor.accountId(), id, SkillData.class);
    Records.version(old, version);
    return records.change(tx, EntityKind.SKILL, old, data);
  }

  // Удаляет данные для `delete` с учётом `tx`.
  public void delete(
      WorkspaceStore.Transaction tx, Actor actor, EntityKind kind, UUID id, Long version) {
    if (!Set.of(EntityKind.SKILL, EntityKind.AUTOMATION).contains(kind))
      throw WorkspaceFailure.invalid("Неверный раздел");
    var e = Records.require(tx, kind, actor.accountId(), id, Object.class);
    Records.version(e, version);
    tx.delete(kind, actor.accountId(), id);
    tx.event(
        actor.accountId(), e.projectId(), kind.name().toLowerCase() + ".deleted", Map.of("id", id));
  }
}
