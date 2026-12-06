// Хранит адрес, транспорт и каталог инструментов, полученный от MCP-сервера.

package dev.ori.core.v3;

import java.util.List;
import java.util.Objects;

public record McpConnection(
    RecordMetadata metadata,
    String name,
    String transport,
    String endpoint,
    List<String> toolIds,
    ConnectionState state) {
  // Проверяет входные значения и копирует списки, чтобы запись оставалась неизменяемой.
  public McpConnection {
    Objects.requireNonNull(metadata, "metadata");
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(transport, "transport");
    Objects.requireNonNull(endpoint, "endpoint");
    Objects.requireNonNull(toolIds, "toolIds");
    toolIds = List.copyOf(toolIds);
    Objects.requireNonNull(state, "state");
  }
}
