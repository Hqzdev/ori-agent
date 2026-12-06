// Кодирует и читает JSON-представления сущностей раннего хранилища. Сопоставляет состояние домена с
// форматом SQLite-адаптера.

package dev.ori.infrastructure.database;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.ori.core.*;
import dev.ori.core.Project;
import dev.ori.core.Run;
import dev.ori.core.RunStatus;
import dev.ori.core.SpecificationRevision;
import dev.ori.core.Task;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

final class StorageCodec {
  private final ObjectMapper mapper = new ObjectMapper();

  // Кодирует значение.
  String encode(Map<String, Object> value) {
    try {
      return mapper.writeValueAsString(value);
    } catch (Exception e) {
      throw new StorageException(StorageException.Kind.CORRUPT_DATA, e);
    }
  }

  // Декодирует значение.
  JsonNode decode(String value) {
    try {
      return mapper.readTree(value);
    } catch (Exception e) {
      throw new StorageException(StorageException.Kind.CORRUPT_DATA, e);
    }
  }

  // Кодирует значение.
  String encode(Project value) {
    return encode(
        Map.ofEntries(
            Map.entry("id", value.id().toString()),
            Map.entry("name", value.name()),
            Map.entry("repositoryPath", value.repositoryPath().toString()),
            Map.entry("createdAt", value.createdAt().toString())));
  }

  // Декодирует проект.
  Project decodeProject(String data) {
    try {
      JsonNode n = decode(data);
      return new Project(
          UUID.fromString(n.get("id").asText()),
          n.get("name").asText(),
          Path.of(n.get("repositoryPath").asText()),
          Instant.parse(n.get("createdAt").asText()));
    } catch (Exception e) {
      throw new StorageException(StorageException.Kind.CORRUPT_DATA, e);
    }
  }

  // Кодирует значение.
  String encode(Run value) {
    return encode(
        Map.ofEntries(
            Map.entry("id", value.id().toString()),
            Map.entry("projectId", value.projectId().toString()),
            Map.entry("goal", value.goal()),
            Map.entry("createdAt", value.createdAt().toString()),
            Map.entry("status", value.status().toString()),
            Map.entry("version", value.version())));
  }

  // Декодирует запуск.
  Run decodeRun(String data) {
    try {
      JsonNode n = decode(data);
      return new Run(
          UUID.fromString(n.get("id").asText()),
          UUID.fromString(n.get("projectId").asText()),
          n.get("goal").asText(),
          Instant.parse(n.get("createdAt").asText()),
          RunStatus.valueOf(n.get("status").asText()),
          n.get("version").asLong());
    } catch (Exception e) {
      throw new StorageException(StorageException.Kind.CORRUPT_DATA, e);
    }
  }

  // Кодирует значение.
  String encode(SpecificationRevision value) {
    return encode(
        Map.ofEntries(
            Map.entry("id", value.id().toString()),
            Map.entry("runId", value.runId().toString()),
            Map.entry("revision", value.revision()),
            Map.entry("content", value.content()),
            Map.entry("createdAt", value.createdAt().toString())));
  }

  // Декодирует данные для `decodeSpecificationRevision` из `data`.
  SpecificationRevision decodeSpecificationRevision(String data) {
    try {
      JsonNode n = decode(data);
      return new SpecificationRevision(
          UUID.fromString(n.get("id").asText()),
          UUID.fromString(n.get("runId").asText()),
          n.get("revision").asInt(),
          n.get("content").asText(),
          Instant.parse(n.get("createdAt").asText()));
    } catch (Exception e) {
      throw new StorageException(StorageException.Kind.CORRUPT_DATA, e);
    }
  }

  // Кодирует значение.
  String encode(Task value) {
    return encode(
        Map.ofEntries(
            Map.entry("id", value.id().toString()),
            Map.entry("projectId", value.projectId().toString()),
            Map.entry("runId", value.runId().toString()),
            Map.entry("title", value.title()),
            Map.entry("acceptanceCriteria", value.acceptanceCriteria()),
            Map.entry("dependencyIds", value.dependencyIds().stream().map(UUID::toString).toList()),
            Map.entry("createdAt", value.createdAt().toString())));
  }

  // Декодирует задачу.
  Task decodeTask(String data) {
    try {
      JsonNode n = decode(data);
      return new Task(
          UUID.fromString(n.get("id").asText()),
          UUID.fromString(n.get("projectId").asText()),
          UUID.fromString(n.get("runId").asText()),
          n.get("title").asText(),
          strings(n.get("acceptanceCriteria")),
          new HashSet<>(strings(n.get("dependencyIds")).stream().map(UUID::fromString).toList()),
          Instant.parse(n.get("createdAt").asText()));
    } catch (Exception e) {
      throw new StorageException(StorageException.Kind.CORRUPT_DATA, e);
    }
  }

  // Определяет результат `strings` по `node`.
  private List<String> strings(JsonNode node) {
    List<String> result = new ArrayList<>();
    node.forEach(n -> result.add(n.asText()));
    return result;
  }
}
