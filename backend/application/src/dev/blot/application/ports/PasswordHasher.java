// Порт хеширования и проверки паролей. Сценарии аккаунта работают с его контрактом, конкретный
// алгоритм выбирает инфраструктура.

package dev.blot.application.ports;

public interface PasswordHasher {
  String hash(String password);

  boolean matches(String password, String hash);
}
