// Порт хеширования и проверки паролей. Сценарии аккаунта работают с его контрактом, конкретный
// алгоритм выбирает инфраструктура.

package dev.ori.application.ports;

public interface PasswordHasher {
  // Хеширует пароль.
  String hash(String password);

  // Сверяет текущее значение с `password`.
  boolean matches(String password, String hash);
}
