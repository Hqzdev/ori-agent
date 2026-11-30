// Каталог типов записей Java v2. Ключи типов используются при сохранении, чтении и публикации
// событий.

package dev.blot.core.workspace;

/** Типы постоянных записей. Имена таблиц выбирает код, а не клиент. */
public enum EntityKind {
  ACCOUNT,
  CHALLENGE,
  AUTH_SESSION,
  DEVICE,
  PAIRING,
  PROJECT,
  CONVERSATION,
  MESSAGE,
  GENERATION,
  MODEL_REQUEST,
  SUMMARY,
  MEMORY,
  RUN,
  SPECIFICATION,
  PLAN,
  TASK,
  TASK_ATTEMPT,
  ASSIGNMENT,
  AGENT_SESSION,
  PROFILE,
  AGENT_CONFIGURATION,
  INBOX,
  ARTIFACT,
  PREPARED_ACTION,
  GRANT,
  TOOL_OPERATION,
  PROVIDER_SETTINGS,
  REVIEW,
  SKILL,
  AUTOMATION,
  BUDGET,
  WORKSPACE_CLEANUP,
  CHECKPOINT
}
