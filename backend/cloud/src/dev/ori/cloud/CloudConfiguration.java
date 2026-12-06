// Собирает Spring-компоненты Java-облака. Выбирает SQLite, настройки секретов, поставщиков почты и
// модели, а также подключает службы аккаунтов, синхронизации, квот и совместной работы.

package dev.ori.cloud;

import dev.ori.application.ports.*;
import dev.ori.cloud.collaboration.*;
import dev.ori.cloud.execution.CloudLeases;
import dev.ori.cloud.identity.*;
import dev.ori.cloud.model.*;
import dev.ori.cloud.relay.*;
import dev.ori.cloud.storage.CloudDatabase;
import dev.ori.infrastructure.workspace.JacksonCodec;
import dev.ori.infrastructure.workspace.provider.*;
import dev.ori.infrastructure.workspace.security.ArgonPasswordHasher;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

@Configuration
public class CloudConfiguration {
  // Определяет результат `teams` по `db`, `tokens`.
  @Bean
  CloudTeams teams(CloudDatabase db, CloudTokens tokens, JsonCodec json, Clock clock) {
    return new CloudTeams(db, tokens, json, clock);
  }

  // Формирует содержимое из `db`, `tokens`.
  @Bean
  CloudPublishedContent publishedContent(
      CloudDatabase db, CloudTokens tokens, Clock clock, JsonCodec json) {
    return new CloudPublishedContent(db, tokens, clock, json);
  }

  // Возвращает `clock` для `CloudConfiguration`.
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  // Возвращает базу данных по `path`.
  @Bean
  CloudDatabase database(@Value("${blot.cloud.database}") String path) {
    return new CloudDatabase(Path.of(path));
  }

  // Возвращает `secrets` для `CloudConfiguration`.
  @Bean
  CloudSecrets secrets() {
    return new CloudSecrets(CloudRuntimeEnvironment.load(System.getenv()));
  }

  // Возвращает токены по `secrets`.
  @Bean
  CloudTokens tokens(CloudSecrets secrets) {
    String key =
        secrets
            .get("cloud.challenge_key")
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "Configure BLOT_CLOUD_CHALLENGE_KEY_FILE with a persistent base64 key"));
    try {
      return new CloudTokens(Base64.getDecoder().decode(key));
    } catch (IllegalArgumentException failure) {
      throw new IllegalStateException(
          "Cloud challenge key must be base64 with at least 32 decoded bytes");
    }
  }

  // Возвращает JSON.
  @Bean
  JsonCodec json() {
    return new JacksonCodec();
  }

  // Возвращает `passwords` для `CloudConfiguration`.
  @Bean
  PasswordHasher passwords() {
    return new ArgonPasswordHasher();
  }

  // Возвращает адрес электронной почты по `secrets`.
  @Bean
  EmailSender email(CloudSecrets secrets) {
    return new SmtpEmailSender(secrets);
  }

  // Определяет результат `rates` по `db`, `tokens`.
  @Bean
  CloudRateLimiter rates(CloudDatabase db, CloudTokens tokens, Clock clock) {
    return new CloudRateLimiter(db, tokens, clock);
  }

  // Возвращает сеансы по `db`.
  @Bean
  CloudSessions sessions(CloudDatabase db, CloudTokens tokens, Clock clock) {
    return new CloudSessions(db, tokens, clock);
  }

  // Формирует разрешение на выполнение из `db`, `tokens`.
  @Bean
  CloudBrowserAuthorization browserAuthorization(
      CloudDatabase db,
      CloudTokens tokens,
      CloudSessions sessions,
      Clock clock,
      @Value("${BLOT_WEB_APP_URL:}") String webOrigin) {
    return new CloudBrowserAuthorization(db, tokens, sessions, clock, webOrigin);
  }

  // Определяет результат `challenges` по `db`, `tokens`.
  @Bean
  CloudEmailChallenges challenges(
      CloudDatabase db,
      CloudTokens tokens,
      EmailSender email,
      CloudRateLimiter rates,
      Clock clock) {
    return new CloudEmailChallenges(db, tokens, email, rates, clock);
  }

  // Возвращает аккаунты по `db`.
  @Bean
  CloudAccounts accounts(
      CloudDatabase db,
      PasswordHasher passwords,
      CloudEmailChallenges challenges,
      CloudSessions sessions,
      Clock clock) {
    return new CloudAccounts(db, passwords, challenges, sessions, clock);
  }

  // Формирует аккаунты из `db`, `secrets`.
  @Bean
  CloudGoogleAccounts googleAccounts(
      CloudDatabase db,
      CloudSecrets secrets,
      JsonCodec json,
      Clock clock,
      CloudSessions sessions,
      PasswordHasher passwords,
      CloudTokens tokens) {
    var verifier =
        new CloudGoogleIdentityVerifier(
            secrets.get("google.web_client_id").orElse(""), json, clock);
    return new CloudGoogleAccounts(db, verifier, sessions, passwords, tokens, clock);
  }

  // Возвращает устройства по `db`.
  @Bean
  CloudDevices devices(CloudDatabase db, Clock clock) {
    return new CloudDevices(db, clock);
  }

  // Определяет результат `pairings` по `db`, `tokens`.
  @Bean
  CloudPairings pairings(CloudDatabase db, CloudTokens tokens, Clock clock) {
    return new CloudPairings(db, tokens, clock);
  }

  // Определяет результат `revocations` по `db`, `tokens`.
  @Bean
  CloudDeviceRevocations revocations(CloudDatabase db, CloudTokens tokens, JsonCodec json) {
    return new CloudDeviceRevocations(db, tokens, json);
  }

  // Определяет результат `relay` по `db`, `json`.
  @Bean
  CloudRelay relay(
      CloudDatabase db,
      JsonCodec json,
      CloudTokens tokens,
      Clock clock,
      @Value("${blot.cloud.relay-bytes}") long maximumBytes) {
    return new CloudRelay(db, json, tokens, clock, maximumBytes);
  }

  // Определяет результат `blobs` по `db`, `tokens`.
  @Bean
  CloudEncryptedBlobs blobs(CloudDatabase db, CloudTokens tokens, Clock clock) {
    return new CloudEncryptedBlobs(db, tokens, clock);
  }

  // Возвращает снимки состояния по `db`.
  @Bean
  CloudSnapshots snapshots(CloudDatabase db, JsonCodec json, Clock clock) {
    return new CloudSnapshots(db, json, clock);
  }

  // Определяет результат `leases` по `db`, `clock`.
  @Bean
  CloudLeases leases(CloudDatabase db, Clock clock) {
    return new CloudLeases(db, clock, Duration.ofSeconds(90));
  }

  // Возвращает провайдера по `secrets`.
  @Bean
  ProviderGateway provider(CloudSecrets secrets, JsonCodec json, Clock clock) {
    return new GigaChatGateway(
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build(),
        json,
        secrets,
        URI.create("https://gigachat.devices.sberbank.ru/api/v1/"),
        URI.create("https://ngw.devices.sberbank.ru:9443/api/v2/oauth"),
        clock);
  }

  // Возвращает квоту по `db`.
  @Bean
  CloudModelQuota quota(
      CloudDatabase db, Clock clock, @Value("${blot.cloud.quota-tokens}") long tokens) {
    return new CloudModelQuota(db, clock, tokens);
  }

  // Возвращает модель по `provider`.
  @Bean
  CloudModelGateway model(ProviderGateway provider, CloudModelQuota quota) {
    return new CloudModelGateway(provider, quota);
  }
}
