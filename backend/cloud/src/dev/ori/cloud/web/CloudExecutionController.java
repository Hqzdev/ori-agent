// Принимает запросы на регистрацию задач, получение и продление аренды исполнителя, отмену и учёт
// внешних действий. Проверку полномочий выполняет CloudLeases.

package dev.ori.cloud.web;

import dev.ori.cloud.execution.CloudLeases;
import dev.ori.cloud.identity.CloudSessions;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/execution")
public final class CloudExecutionController {
  public record Task(UUID taskID) {}

  public record Acquire(UUID taskID, UUID holderID) {}

  public record Authority(UUID taskID, UUID holderID, long generation) {}

  public record Action(UUID taskID, UUID holderID, long generation, UUID actionID, String digest) {}

  public record ActionResult(UUID taskID, UUID actionID, String digest, String state) {}

  private final CloudSessions sessions;
  private final CloudLeases leases;

  // Создаёт `CloudExecutionController` с указанными значениями `sessions`, `leases`.
  public CloudExecutionController(CloudSessions sessions, CloudLeases leases) {
    this.sessions = sessions;
    this.leases = leases;
  }

  // Принимает запрос `/tasks` и передаёт его прикладному обработчику.
  @PostMapping("/tasks")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void register(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody CloudLeases.Registration request) {
    leases.register(sessions.require(auth, true), request);
  }

  // Принимает запрос `/acquire` и передаёт его прикладному обработчику.
  @PostMapping("/acquire")
  public CloudLeases.Lease acquire(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody Acquire request) {
    return leases.acquire(sessions.require(auth, true), request.taskID(), request.holderID());
  }

  // Принимает запрос `/renew` и передаёт его прикладному обработчику.
  @PostMapping("/renew")
  public CloudLeases.Lease renew(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody Authority request) {
    return leases.renew(
        sessions.require(auth, true), request.taskID(), request.holderID(), request.generation());
  }

  // Принимает запрос `/check` и передаёт его прикладному обработчику.
  @PostMapping("/check")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void check(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody Authority request) {
    leases.check(
        sessions.require(auth, true), request.taskID(), request.holderID(), request.generation());
  }

  // Принимает запрос `/release` и передаёт его прикладному обработчику.
  @PostMapping("/release")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void release(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody Authority request) {
    leases.release(
        sessions.require(auth, true), request.taskID(), request.holderID(), request.generation());
  }

  // Принимает запрос `/cancel` и передаёт его прикладному обработчику.
  @PostMapping("/cancel")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void cancel(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody Task request) {
    leases.cancel(sessions.require(auth, true), request.taskID());
  }

  // Принимает запрос `/actions/begin` и передаёт его прикладному обработчику.
  @PostMapping("/actions/begin")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void begin(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody Action request) {
    leases.beginAction(
        sessions.require(auth, true),
        request.taskID(),
        request.holderID(),
        request.generation(),
        request.actionID(),
        request.digest());
  }

  // Принимает запрос `/actions/finish` и передаёт его прикладному обработчику.
  @PostMapping("/actions/finish")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void finish(
      @RequestHeader(value = "Authorization", required = false) String auth,
      @RequestBody ActionResult request) {
    leases.finishAction(
        sessions.require(auth, true),
        request.taskID(),
        request.actionID(),
        request.digest(),
        request.state());
  }
}
