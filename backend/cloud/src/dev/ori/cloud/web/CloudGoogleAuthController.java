// Принимает запрос входа с Google ID token и nonce. Передаёт проверку личности и создание сессии в
// CloudGoogleAccounts.

package dev.ori.cloud.web;

import dev.ori.cloud.identity.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/auth/google")
public final class CloudGoogleAuthController {
  public record Input(String idToken, String nonce) {}

  private final CloudGoogleAccounts accounts;
  private final CloudRateLimiter rates;

  // Создаёт `CloudGoogleAuthController` с указанными значениями `accounts`, `rates`.
  public CloudGoogleAuthController(CloudGoogleAccounts accounts, CloudRateLimiter rates) {
    this.accounts = accounts;
    this.rates = rates;
  }

  // Передаёт данные пользователя сценарию входа и обрабатывает его результат.
  @PostMapping("/login")
  public CloudSessions.Tokens login(@RequestBody Input input, HttpServletRequest request) {
    rates.check("google-login:" + request.getRemoteAddr(), 30, Duration.ofMinutes(15));
    return accounts.login(input.idToken(), input.nonce());
  }
}
