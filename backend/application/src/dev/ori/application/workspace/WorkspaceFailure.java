// Исключение сценария workspace с HTTP-статусом, кодом ошибки и необязательной ссылкой на запись.
// Через него API и фоновые процессы различают, например, конфликт и необходимость подтверждения.

package dev.ori.application.workspace;

/** Ожидаемая ошибка сценария без секретных технических подробностей. */
public final class WorkspaceFailure extends RuntimeException {
  private final int status;
  private final String code;
  private final java.util.UUID resourceId;

  // Передаёт параметры основному конструктору `WorkspaceFailure`, подставляя значения этой
  // перегрузки.
  public WorkspaceFailure(int status, String code, String message) {
    this(status, code, message, null);
  }

  // Собирает исходные данные для `WorkspaceFailure`, включая `status`, `code`, `message`.
  private WorkspaceFailure(int status, String code, String message, java.util.UUID resourceId) {
    super(message);
    this.status = status;
    this.code = code;
    this.resourceId = resourceId;
  }

  // Определяет результат `forResource` по `id`.
  public WorkspaceFailure forResource(java.util.UUID id) {
    return new WorkspaceFailure(status, code, getMessage(), id);
  }

  // Возвращает `resourceId` для `WorkspaceFailure`.
  public java.util.UUID resourceId() {
    return resourceId;
  }

  // Возвращает статус.
  public int status() {
    return status;
  }

  // Возвращает код.
  public String code() {
    return code;
  }

  // Создаёт ошибку для некорректного запроса.
  public static WorkspaceFailure invalid(String message) {
    return new WorkspaceFailure(400, "validation", message);
  }

  // Создаёт ошибку для отсутствующей записи.
  public static WorkspaceFailure missing() {
    return new WorkspaceFailure(404, "not_found", "Запись не найдена");
  }

  // Создаёт ошибку для конфликта состояния.
  public static WorkspaceFailure conflict(String message) {
    return new WorkspaceFailure(409, "version_conflict", message);
  }
}
