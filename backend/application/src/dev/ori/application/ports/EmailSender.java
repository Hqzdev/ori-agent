// Порт отправки писем. Сценарии проверки почты передают адресата и содержимое, реализация
// определяет протокол доставки.

package dev.ori.application.ports;

public interface EmailSender {
  // Отправляет код.
  void sendCode(String email, String code, String purpose);
}
