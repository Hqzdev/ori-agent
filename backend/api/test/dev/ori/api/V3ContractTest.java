// Десериализует общие фикстуры v3 в сгенерированные Java-типы. Проверяет форму записей и
// соответствие каталога состояний контракту.

package dev.ori.api;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.core.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.module.SimpleModule;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class V3ContractTest {
  // Возвращает результат `mapper` для текущего состояния `V3ContractTest`.
  private ObjectMapper mapper() {
    var module = new SimpleModule();
    module.addSerializer(
        Instant.class,
        new JsonSerializer<Instant>() {
          // Преобразует для передачи значение.
          @Override
          public void serialize(Instant value, JsonGenerator g, SerializerProvider p)
              throws IOException {
            g.writeString(value.toString());
          }
        });
    module.addDeserializer(
        Instant.class,
        new JsonDeserializer<Instant>() {
          // Определяет результат `deserialize` по `p`, `c`.
          @Override
          public Instant deserialize(JsonParser p, DeserializationContext c) throws IOException {
            return Instant.parse(p.getValueAsString());
          }
        });
    return new ObjectMapper().registerModule(module);
  }

  // Проверяет ожидаемое поведение в сценарии `everyPublicRecordRoundTrips`.
  @Test
  void everyPublicRecordRoundTrips() throws Exception {
    var mapper = mapper();
    var dir = Path.of(System.getProperty("ori.fixtures")).getParent().resolve("v3");
    for (String name :
        java.util.List.of(
            "Project",
            "Account",
            "Device",
            "TrustedPair",
            "Workspace",
            "AgentProfile",
            "AgentConfigurationRevision",
            "Conversation",
            "Message",
            "Message-rich",
            "Task",
            "TaskAttempt",
            "Assignment",
            "AgentSession",
            "AgentMessage",
            "PreparedAction",
            "ApprovalGrant",
            "ToolInvocation",
            "Artifact",
            "MemoryEntry",
            "ContextSummary",
            "Connection",
            "McpConnection",
            "Automation",
            "AutomationRun",
            "BudgetLedger",
            "SyncCursor",
            "ConversationParticipant",
            "MessageReaction",
            "ConversationReadPosition",
            "Skill",
            "SkillRevision",
            "RecordChange",
            "RecordTombstone",
            "ReplicationCheckpoint",
            "ConflictingRevision",
            "ExecutionLease")) {
      var type = Class.forName("dev.ori.core.v3." + name.split("-")[0]);
      var original = mapper.readTree(dir.resolve(name + ".json").toFile());
      var value = mapper.treeToValue(original, type);
      assertEquals(original, mapper.readTree(mapper.writeValueAsBytes(value)), name);
    }
  }

  // Проверяет состояние в сценарии `everyEnumMatchesTheSharedStateCatalog`.
  @Test
  void everyEnumMatchesTheSharedStateCatalog() throws Exception {
    var mapper = mapper();
    var states =
        mapper.readTree(
            Path.of(System.getProperty("ori.fixtures"))
                .getParent()
                .resolve("v3/states.json")
                .toFile());
    for (var entry : states.properties()) {
      var type = Class.forName("dev.ori.core.v3." + entry.getKey());
      assertEquals(entry.getValue(), mapper.valueToTree(type.getEnumConstants()), entry.getKey());
    }
  }

  // Проверяет ожидаемое поведение в сценарии `countersRejectInvalidValues`.
  @Test
  void countersRejectInvalidValues() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new dev.ori.core.v3.ExecutionContext(
                java.util.UUID.randomUUID(),
                java.util.UUID.randomUUID(),
                java.util.UUID.randomUUID(),
                -1,
                null));
  }
}
