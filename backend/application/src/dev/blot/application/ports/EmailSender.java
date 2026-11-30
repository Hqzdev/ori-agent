// Порт отправки писем. Сценарии проверки почты передают адресата и содержимое, реализация
// определяет протокол доставки.

package dev.blot.application.ports;

public interface EmailSender {
  void sendCode(String email, String code, String purpose);
}
