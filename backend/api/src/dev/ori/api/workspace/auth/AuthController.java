// Реализует локальную авторизацию v2: регистрацию, проверку почты, вход, выход и восстановление
// пароля. Передаёт правила аккаунтов и сессий прикладным сервисам.

package dev.ori.api.workspace.auth;

import dev.ori.api.workspace.transport.RequestActor;
import dev.ori.application.workspace.*;
import dev.ori.application.workspace.conversation.SessionService;
import dev.ori.application.workspace.identity.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v2/auth")
public final class AuthController {
  public record Credentials(String email, String password, String name, boolean remember) {}

  public record Verify(String email, String code) {}

  public record Reset(String email, String code, String password) {}

  private final AccountService accounts;
  private final SessionService sessions;
  private final RequestActor actor;
  private final LoginThrottle throttle = new LoginThrottle();

  // Создаёт `AuthController` с переданными зависимостями для выполнения его операций.
  public AuthController(AccountService accounts, SessionService sessions, RequestActor actor) {
    this.accounts = accounts;
    this.sessions = sessions;
    this.actor = actor;
  }

  // Принимает запрос `/register` и передаёт его прикладному обработчику.
  @PostMapping("/register")
  public Object register(@RequestBody Credentials body, HttpServletRequest req) {
    actor.requireLocal(req);
    throttle.check(req.getRemoteAddr() + ":" + body.email());
    return accounts.registerAccount(body.email(), body.password(), body.name());
  }

  // Принимает запрос `/verify` и передаёт его прикладному обработчику.
  @PostMapping("/verify")
  public Object verify(@RequestBody Verify body, HttpServletRequest req) {
    actor.requireLocal(req);
    return accounts.verifyEmail(body.email(), body.code());
  }

  // Принимает запрос `/resend` и передаёт его прикладному обработчику.
  @PostMapping("/resend")
  public Object resend(@RequestBody Verify body, HttpServletRequest req) {
    actor.requireLocal(req);
    accounts.resend(body.email());
    return Map.of("sent", true);
  }

  // Передаёт данные пользователя сценарию входа и обрабатывает его результат.
  @PostMapping("/login")
  public Object login(@RequestBody Credentials body, HttpServletRequest req) {
    actor.requireLocal(req);
    throttle.check(req.getRemoteAddr() + ":" + body.email());
    var user = accounts.credentials(body.email(), body.password());
    return Map.of(
        "session",
        sessions.create(user.id(), null, body.remember()),
        "account",
        accounts.me(new dev.ori.core.workspace.identity.Actor(user.id(), null, null, true)));
  }

  // Завершает текущую сессию входа.
  @PostMapping("/logout")
  public Object logout(HttpServletRequest req) {
    sessions.logout(actor.require(req));
    return Map.of("signedOut", true);
  }

  // Отвечает данными на запрос `/me`.
  @GetMapping("/me")
  public Object me(HttpServletRequest req) {
    return accounts.me(actor.require(req));
  }

  // Принимает запрос `/password/request` и передаёт его прикладному обработчику.
  @PostMapping("/password/request")
  public Object request(@RequestBody Verify body, HttpServletRequest req) {
    actor.requireLocal(req);
    throttle.check(req.getRemoteAddr() + ":" + body.email());
    accounts.requestReset(body.email());
    return Map.of("accepted", true);
  }

  // Принимает запрос `/password/reset` и передаёт его прикладному обработчику.
  @PostMapping("/password/reset")
  public Object reset(@RequestBody Reset body, HttpServletRequest req) {
    actor.requireLocal(req);
    accounts.reset(body.email(), body.code(), body.password());
    return Map.of("changed", true);
  }
}
