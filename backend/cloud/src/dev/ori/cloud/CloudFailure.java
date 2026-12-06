// Описывает управляемый отказ облачного сценария. Содержит статус и машинный код, которые HTTP-слой
// преобразует в ответ.

package dev.ori.cloud;

public final class CloudFailure extends RuntimeException {
  private final int status;
  private final String code;

  // Создаёт `CloudFailure` с указанными значениями `status`, `code`.
  public CloudFailure(int status, String code) {
    super(code);
    this.status = status;
    this.code = code;
  }

  // Возвращает статус.
  public int status() {
    return status;
  }

  // Возвращает код.
  public String code() {
    return code;
  }
}
