// Связывает компоненты локального сервера: SQLite, системный мост, хранилище секретов, модельный
// провайдер и прикладные сервисы. Здесь выбираются конкретные реализации портов и подключаются
// фоновые обработчики.

package dev.ori.api.workspace;

import dev.ori.api.workspace.commands.BasicCommands;
import dev.ori.api.workspace.commands.GitCommands;
import dev.ori.api.workspace.commands.LibraryCommands;
import dev.ori.api.workspace.commands.WorkflowCommands;
import dev.ori.api.workspace.installation.InstallationConfiguration;
import dev.ori.application.ports.*;
import dev.ori.application.ports.ArtifactStore;
import dev.ori.application.ports.EmailSender;
import dev.ori.application.ports.GitGateway;
import dev.ori.application.ports.JsonCodec;
import dev.ori.application.ports.PasswordHasher;
import dev.ori.application.ports.ProcessGateway;
import dev.ori.application.ports.ProjectAccess;
import dev.ori.application.ports.ProviderGateway;
import dev.ori.application.ports.SecretStore;
import dev.ori.application.ports.WorkspaceStore;
import dev.ori.application.workspace.*;
import dev.ori.application.workspace.Records;
import dev.ori.application.workspace.WorkspaceMaintenance;
import dev.ori.application.workspace.agent.AgentCommunicationTools;
import dev.ori.application.workspace.agent.AgentExecutionService;
import dev.ori.application.workspace.agent.AgentFiles;
import dev.ori.application.workspace.agent.AgentResultService;
import dev.ori.application.workspace.agent.DelegationService;
import dev.ori.application.workspace.agent.RoleCatalog;
import dev.ori.application.workspace.artifact.ArtifactMaintenance;
import dev.ori.application.workspace.automation.AutomationService;
import dev.ori.application.workspace.billing.BudgetService;
import dev.ori.application.workspace.billing.BudgetedProvider;
import dev.ori.application.workspace.commands.CommandDispatcher;
import dev.ori.application.workspace.commands.ToolDefinitions;
import dev.ori.application.workspace.conversation.ContextBuilder;
import dev.ori.application.workspace.conversation.ContextCompactor;
import dev.ori.application.workspace.conversation.ConversationLifecycle;
import dev.ori.application.workspace.conversation.ConversationService;
import dev.ori.application.workspace.conversation.MemoryService;
import dev.ori.application.workspace.conversation.SessionService;
import dev.ori.application.workspace.data.DataLifecycleService;
import dev.ori.application.workspace.execution.GenerationStateService;
import dev.ori.application.workspace.execution.GenerationWorker;
import dev.ori.application.workspace.execution.PreparedActionExecutor;
import dev.ori.application.workspace.execution.RetryService;
import dev.ori.application.workspace.execution.RetryingProvider;
import dev.ori.application.workspace.execution.RunService;
import dev.ori.application.workspace.execution.SerializedProvider;
import dev.ori.application.workspace.execution.ToolHistory;
import dev.ori.application.workspace.execution.ToolRecoveryService;
import dev.ori.application.workspace.execution.ToolService;
import dev.ori.application.workspace.execution.WorkflowScheduler;
import dev.ori.application.workspace.git.GitOperationService;
import dev.ori.application.workspace.git.GitPreparationService;
import dev.ori.application.workspace.identity.AccountService;
import dev.ori.application.workspace.identity.DeviceService;
import dev.ori.application.workspace.identity.EmailChallengeService;
import dev.ori.application.workspace.identity.TokenGenerator;
import dev.ori.application.workspace.integrations.IntegrationService;
import dev.ori.application.workspace.library.LegacyImportService;
import dev.ori.application.workspace.library.LibraryService;
import dev.ori.application.workspace.permissions.PermissionService;
import dev.ori.application.workspace.profile.ProfileService;
import dev.ori.application.workspace.projects.ProjectService;
import dev.ori.application.workspace.providers.ModelStreamingService;
import dev.ori.application.workspace.providers.ProviderCertificateService;
import dev.ori.application.workspace.providers.ProviderSettingsService;
import dev.ori.application.workspace.review.ReviewService;
import dev.ori.application.workspace.statistics.StatisticsService;
import dev.ori.core.workspace.profile.ProfileData;
import dev.ori.infrastructure.workspace.*;
import dev.ori.infrastructure.workspace.InstallationLock;
import dev.ori.infrastructure.workspace.JacksonCodec;
import dev.ori.infrastructure.workspace.artifacts.LocalArtifactStore;
import dev.ori.infrastructure.workspace.database.SqliteWorkspaceStore;
import dev.ori.infrastructure.workspace.execution.MacPlatformBridge;
import dev.ori.infrastructure.workspace.execution.VirtualMachineProcessGateway;
import dev.ori.infrastructure.workspace.git.LocalGitGateway;
import dev.ori.infrastructure.workspace.git.LocalWorkspaceCleaner;
import dev.ori.infrastructure.workspace.projects.LocalProjectAccess;
import dev.ori.infrastructure.workspace.projects.MacProjectAccess;
import dev.ori.infrastructure.workspace.provider.GigaChatGateway;
import dev.ori.infrastructure.workspace.provider.PemCertificates;
import dev.ori.infrastructure.workspace.provider.SmtpEmailSender;
import dev.ori.infrastructure.workspace.security.ArgonPasswordHasher;
import dev.ori.infrastructure.workspace.security.ConfiguredSecretStore;
import dev.ori.infrastructure.workspace.security.MacKeychainSecretStore;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.*;
import java.time.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;

/** Единственное место выбора реальных адаптеров. */
@Configuration
public class WorkspaceConfiguration {
  // Возвращает `jsonCodec` для `WorkspaceConfiguration`.
  @Bean
  JsonCodec jsonCodec() {
    return new JacksonCodec();
  }

  // Возвращает `workspaceClock` для `WorkspaceConfiguration`.
  @Bean
  Clock workspaceClock() {
    return Clock.systemUTC();
  }

  // Возвращает `tokenGenerator` для `WorkspaceConfiguration`.
  @Bean
  TokenGenerator tokenGenerator() {
    return new TokenGenerator();
  }

  // Возвращает записи по `clock`.
  @Bean
  Records records(Clock clock) {
    return new Records(clock);
  }

  // Определяет результат `installationLock` по `path`.
  @Bean(destroyMethod = "close")
  InstallationLock installationLock(@Value("${blot.database:blot.db}") String path) {
    return new InstallationLock(Path.of(path));
  }

  // Определяет результат `workspaceStore` по `database`, `json`.
  @Bean
  WorkspaceStore workspaceStore(
      @Value("${blot.database:blot.db}") String database,
      JsonCodec json,
      Clock clock,
      InstallationLock lock) {
    return new SqliteWorkspaceStore(Path.of(database), json, clock);
  }

  // Возвращает `passwordHasher` для `WorkspaceConfiguration`.
  @Bean
  PasswordHasher passwordHasher() {
    return new ArgonPasswordHasher();
  }

  // Определяет результат `platformBridge` по `json`, `mode`.
  @Bean
  MacPlatformBridge platformBridge(
      JsonCodec json, @Value("${blot.platform-bridge:disabled}") String mode) {
    return new MacPlatformBridge(json, mode.equals("stdio"));
  }

  // Формирует конфигурацию из `environment`.
  @Bean
  InstallationConfiguration installationConfiguration(Environment environment) {
    return new InstallationConfiguration(environment);
  }

  // Определяет результат `secrets` по `bridge`, `configuration`.
  @Bean
  SecretStore secrets(MacPlatformBridge bridge, InstallationConfiguration configuration) {
    return new ConfiguredSecretStore(configuration.secrets(), new MacKeychainSecretStore(bridge));
  }

  // Определяет результат `emailSender` по `secrets`.
  @Bean
  EmailSender emailSender(SecretStore secrets) {
    return new SmtpEmailSender(secrets);
  }

  // Определяет результат `challenges` по `store`, `sender`.
  @Bean
  EmailChallengeService challenges(
      WorkspaceStore store,
      EmailSender sender,
      PasswordHasher hasher,
      Clock clock,
      Records records,
      TokenGenerator tokens) {
    return new EmailChallengeService(store, sender, hasher, clock, records, tokens);
  }

  // Возвращает аккаунты по `store`.
  @Bean
  AccountService accounts(
      WorkspaceStore store,
      PasswordHasher hasher,
      EmailChallengeService challenges,
      Records records,
      Clock clock) {
    return new AccountService(store, hasher, challenges, records, clock);
  }

  // Возвращает сеансы по `store`.
  @Bean
  SessionService sessions(
      WorkspaceStore store, TokenGenerator tokens, Records records, Clock clock) {
    return new SessionService(store, tokens, records, clock);
  }

  // Возвращает устройства по `store`.
  @Bean
  DeviceService devices(
      WorkspaceStore store,
      Records records,
      Clock clock,
      TokenGenerator tokens,
      SessionService sessions) {
    return new DeviceService(store, records, clock, tokens, sessions);
  }

  // Возвращает разговоры по `records`.
  @Bean
  ConversationService conversations(Records records) {
    return new ConversationService(records);
  }

  // Возвращает память по `store`.
  @Bean
  MemoryService memory(WorkspaceStore store, Records records) {
    return new MemoryService(store, records);
  }

  // Определяет результат `retries` по `records`, `conversations`.
  @Bean
  RetryService retries(Records records, ConversationService conversations) {
    return new RetryService(records, conversations);
  }

  // Возвращает настройки по `store`.
  @Bean
  ProviderSettingsService settings(
      WorkspaceStore store, Records records, InstallationConfiguration configuration) {
    return new ProviderSettingsService(store, records, configuration.provider());
  }

  // Определяет результат `budgets` по `store`, `records`.
  @Bean(initMethod = "recover")
  BudgetService budgets(WorkspaceStore store, Records records) {
    return new BudgetService(store, records);
  }

  // Возвращает провайдера по `json`.
  @Bean(initMethod = "recover")
  SerializedProvider provider(
      JsonCodec json,
      SecretStore secrets,
      Clock clock,
      BudgetService budgets,
      Records records,
      WorkspaceStore storeForQueue,
      ProviderSettingsService settings,
      @Value("${blot.provider.url:https://api.giga.chat/v1/}") String url,
      @Value("${blot.provider.oauth:https://ngw.devices.sberbank.ru:9443/api/v2/oauth}")
          String oauth) {
    var gateway =
        new GigaChatGateway(
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build(),
            json,
            secrets,
            URI.create(url),
            URI.create(oauth),
            clock);
    return new SerializedProvider(
        new RetryingProvider(new BudgetedProvider(gateway, budgets, settings, json)),
        storeForQueue,
        records);
  }

  // Определяет результат `compactor` по `provider`, `json`.
  @Bean
  ContextCompactor compactor(ProviderGateway provider, JsonCodec json) {
    return new ContextCompactor(provider, json);
  }

  // Определяет результат `contextBuilder` по `store`, `provider`.
  @Bean
  ContextBuilder contextBuilder(
      WorkspaceStore store,
      ProviderGateway provider,
      MemoryService memory,
      Records records,
      ContextCompactor compactor,
      JsonCodec json) {
    return new ContextBuilder(store, provider, memory, records, compactor, json);
  }

  // Определяет результат `dispatcher` по `store`, `json`.
  @Bean
  CommandDispatcher dispatcher(
      WorkspaceStore store,
      JsonCodec json,
      TokenGenerator tokens,
      ConversationService conversations,
      MemoryService memory,
      ProviderSettingsService settings,
      DeviceService devices,
      BudgetService budgets,
      ProjectService projects,
      RunService runs,
      PermissionService permissions,
      Records records,
      IntegrationService integration,
      ProfileService profiles,
      RetryService retries) {
    var dispatcher = new CommandDispatcher(store, json, tokens);
    new BasicCommands(dispatcher, json, conversations, memory, settings, devices, budgets);
    new WorkflowCommands(dispatcher, json, projects, runs, permissions, records, integration);
    dispatcher.register(
        "profile.save",
        (tx, a, c) -> {
          var p = json.convert(c.payload(), ProfileChange.class);
          return profiles.save(tx, a, c.projectId(), p.id(), c.expectedVersion(), p.data());
        });
    dispatcher.register(
        "task.retry",
        (tx, a, c) ->
            retries.retryTask(
                tx, a, UUID.fromString((String) c.payload().get("id")), c.expectedVersion()));
    dispatcher.register(
        "generation.retry",
        (tx, a, c) ->
            retries.retryConversation(
                tx, a, UUID.fromString((String) c.payload().get("id")), c.expectedVersion()));
    return dispatcher;
  }

  // Определяет результат `git` по `path`.
  @Bean
  GitGateway git(@Value("${blot.workspaces:.build/blot-workspaces}") String path) {
    return new LocalGitGateway(Path.of(path));
  }

  // Определяет результат `artifactStore` по `path`.
  @Bean
  ArtifactStore artifactStore(@Value("${blot.artifacts:.build/blot-artifacts}") String path) {
    return new LocalArtifactStore(Path.of(path));
  }

  // Определяет результат `processes` по `path`, `bridge`.
  @Bean
  ProcessGateway processes(
      @Value("${blot.data-directory}") String path, MacPlatformBridge bridge, JsonCodec json) {
    return new VirtualMachineProcessGateway(Path.of(path).resolve("vm/jobs"), bridge, json);
  }

  // Возвращает разрешения по `records`.
  @Bean
  PermissionService permissions(
      Records records, JsonCodec json, TokenGenerator tokens, Clock clock) {
    return new PermissionService(records, json, tokens, clock);
  }

  // Возвращает роли.
  @Bean
  RoleCatalog roles() {
    return new RoleCatalog();
  }

  // Возвращает проекты по `git`.
  @Bean
  ProjectService projects(GitGateway git, Records records, ProjectAccess access) {
    return new ProjectService(git, records, access);
  }

  // Возвращает запуски по `records`.
  @Bean
  RunService runs(Records records, ConversationService conversations, RoleCatalog roles) {
    return new RunService(records, conversations, roles);
  }

  // Определяет результат `integration` по `store`, `records`.
  @Bean
  IntegrationService integration(WorkspaceStore store, Records records) {
    return new IntegrationService(store, records);
  }

  // Возвращает профили по `store`.
  @Bean
  ProfileService profiles(
      WorkspaceStore store,
      Records records,
      RoleCatalog roles,
      ToolDefinitions tools,
      ProviderSettingsService settings) {
    return new ProfileService(store, records, roles, tools, settings);
  }

  // Возвращает планировщик по `store`.
  @Bean
  WorkflowScheduler scheduler(
      WorkspaceStore store,
      Records records,
      ConversationService conversations,
      GitGateway git,
      ProfileService profiles,
      IntegrationService integration,
      ArtifactStore artifacts) {
    return new WorkflowScheduler(
        store, records, conversations, git, profiles, integration, artifacts);
  }

  // Определяет результат `reviews` по `records`.
  @Bean
  ReviewService reviews(Records records) {
    return new ReviewService(records);
  }

  // Определяет результат `delegation` по `store`, `records`.
  @Bean
  DelegationService delegation(WorkspaceStore store, Records records) {
    return new DelegationService(store, records);
  }

  // Формирует действия из `store`, `records`.
  @Bean
  PreparedActionExecutor preparedActions(
      WorkspaceStore store,
      Records records,
      PermissionService permissions,
      GitGateway git,
      ProcessGateway processes,
      ArtifactStore artifacts,
      TokenGenerator tokens,
      AgentFiles files) {
    return new PreparedActionExecutor(
        store, records, permissions, git, processes, artifacts, tokens, files);
  }

  // Формирует инструменты из `store`, `records`.
  @Bean
  AgentCommunicationTools communicationTools(WorkspaceStore store, Records records) {
    return new AgentCommunicationTools(store, records);
  }

  // Возвращает инструменты по `store`.
  @Bean
  ToolService tools(
      WorkspaceStore store,
      PermissionService permissions,
      GitGateway git,
      JsonCodec json,
      TokenGenerator tokens,
      DelegationService delegation,
      ToolDefinitions definitions,
      AgentFiles files,
      PreparedActionExecutor actions,
      AgentCommunicationTools communication) {
    return new ToolService(
        store,
        permissions,
        git,
        json,
        tokens,
        delegation,
        definitions,
        files,
        actions,
        communication);
  }

  // Возвращает инструменты, которые доступны в текущем контексте.
  @Bean
  ToolDefinitions definitions() {
    return new ToolDefinitions();
  }

  // Формирует файлы из `store`, `tokens`.
  @Bean
  AgentFiles agentFiles(
      WorkspaceStore store, TokenGenerator tokens, ArtifactStore artifacts, Records records) {
    return new AgentFiles(store, tokens, artifacts, records);
  }

  // Определяет результат `streaming` по `store`, `records`.
  @Bean
  ModelStreamingService streaming(
      WorkspaceStore store,
      Records records,
      ProviderGateway provider,
      ConversationService conversations) {
    return new ModelStreamingService(store, records, provider, conversations);
  }

  // Определяет результат `generationStates` по `store`, `records`.
  @Bean
  GenerationStateService generationStates(WorkspaceStore store, Records records) {
    return new GenerationStateService(store, records);
  }

  // Формирует результаты из `store`, `records`.
  @Bean
  AgentResultService agentResults(
      WorkspaceStore store,
      Records records,
      ReviewService reviews,
      GitGateway git,
      ArtifactStore artifacts,
      WorkflowScheduler scheduler,
      JsonCodec json) {
    return new AgentResultService(store, records, reviews, git, artifacts, scheduler, json);
  }

  // Формирует историю из `store`, `conversations`.
  @Bean
  ToolHistory toolHistory(
      WorkspaceStore store, ConversationService conversations, ToolService tools, JsonCodec json) {
    return new ToolHistory(store, conversations, tools, json);
  }

  // Формирует выполнение из `store`, `records`.
  @Bean
  AgentExecutionService agentExecution(
      WorkspaceStore store,
      Records records,
      ConversationService conversations,
      ContextBuilder context,
      ModelStreamingService streaming,
      ToolService tools,
      AgentResultService results,
      JsonCodec json,
      ProfileService profiles,
      ToolHistory toolHistory) {
    return new AgentExecutionService(
        store, records, conversations, context, streaming, tools, results, profiles, toolHistory);
  }

  // Определяет результат `worker` по `store`, `records`.
  @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
      name = "blot.worker.enabled",
      havingValue = "true",
      matchIfMissing = true)
  @Bean(initMethod = "start", destroyMethod = "close")
  GenerationWorker worker(
      WorkspaceStore store,
      Records records,
      WorkspaceStore storeForQueue,
      ProviderSettingsService settings,
      ContextBuilder context,
      RunService runs,
      WorkflowScheduler scheduler,
      JsonCodec json,
      ModelStreamingService streaming,
      AgentExecutionService agents,
      GenerationStateService states,
      ToolRecoveryService recovery,
      GitOperationService gitRecovery,
      WorkspaceMaintenance workspaceMaintenance) {
    return new GenerationWorker(
        store, records, settings, context, runs, scheduler, json, streaming, agents, states);
  }

  // Определяет результат `library` по `records`, `roles`.
  @Bean
  LibraryService library(Records records, RoleCatalog roles) {
    return new LibraryService(records, roles);
  }

  // Определяет результат `automations` по `store`, `records`.
  @Bean(destroyMethod = "close")
  AutomationService automations(
      WorkspaceStore store,
      Records records,
      Clock clock,
      CommandDispatcher commands,
      JsonCodec json,
      LibraryService library,
      RunService runs,
      @Value("${blot.automations.enabled:true}") boolean enabled) {
    var service = new AutomationService(store, records, clock, commands);
    new LibraryCommands(commands, json, library, service, runs);
    if (enabled) service.start();
    return service;
  }

  // Формирует операции из `store`, `records`.
  @Bean(initMethod = "start", destroyMethod = "close")
  GitOperationService gitOperations(
      WorkspaceStore store,
      Records records,
      PermissionService permissions,
      GitGateway git,
      TokenGenerator tokens,
      GitPreparationService preparation,
      CommandDispatcher commands,
      JsonCodec json) {
    var service = new GitOperationService(store, records, permissions, git, tokens);
    new GitCommands(commands, json, service, preparation);
    return service;
  }

  // Определяет результат `toolRecovery` по `store`, `records`.
  @Bean(initMethod = "start", destroyMethod = "close")
  ToolRecoveryService toolRecovery(
      WorkspaceStore store,
      Records records,
      AgentFiles files,
      GitGateway git,
      TokenGenerator tokens,
      CommandDispatcher commands) {
    var service = new ToolRecoveryService(store, records, files, git, tokens);
    for (String command : java.util.List.of("tool.reconcile", "tool.abandon"))
      commands.register(
          command,
          (tx, a, c) ->
              service.request(
                  tx,
                  a,
                  UUID.fromString((String) c.payload().get("id")),
                  c.expectedVersion(),
                  command.equals("tool.abandon")));
    return service;
  }

  // Определяет результат `dataLifecycle` по `store`, `records`.
  @Bean
  DataLifecycleService dataLifecycle(
      WorkspaceStore store, Records records, CommandDispatcher commands, JsonCodec json) {
    var service = new DataLifecycleService(store, records);
    commands.register(
        "project.delete",
        (tx, a, c) -> {
          var p = json.convert(c.payload(), java.util.Map.class);
          service.deleteProject(
              tx, a, java.util.UUID.fromString((String) p.get("id")), c.expectedVersion());
          return java.util.Map.of("deleted", true);
        });
    return service;
  }

  // Определяет результат `artifactMaintenance` по `store`, `artifacts`.
  @Bean(initMethod = "start", destroyMethod = "close")
  ArtifactMaintenance artifactMaintenance(
      WorkspaceStore store, ArtifactStore artifacts, Clock clock) {
    return new ArtifactMaintenance(store, artifacts, clock);
  }

  // Определяет результат `workspaceMaintenance` по `store`, `records`.
  @Bean(initMethod = "start", destroyMethod = "close")
  WorkspaceMaintenance workspaceMaintenance(
      WorkspaceStore store,
      Records records,
      ProjectAccess access,
      @Value("${blot.workspaces:.build/blot-workspaces}") String path) {
    // В App Sandbox bookmarks восстанавливаются до работы с очередью удаления.
    return new WorkspaceMaintenance(store, new LocalWorkspaceCleaner(Path.of(path)), records);
  }

  // Формирует импорт из `projects`, `artifacts`.
  @Bean
  LegacyImportService legacyImport(
      ProjectService projects,
      ArtifactStore artifacts,
      Records records,
      JsonCodec json,
      CommandDispatcher commands) {
    var service = new LegacyImportService(projects, artifacts, records, json);
    commands.register(
        "legacy.adopt",
        (tx, actor, command) -> {
          var payload = json.convert(command.payload(), LegacyAdoption.class);
          return service.adopt(tx, actor, payload.sourceProjectId(), payload.confirmed());
        });
    return service;
  }

  record LegacyAdoption(UUID sourceProjectId, boolean confirmed) {}

  // Формирует доступ.
  @Bean
  @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
      name = "blot.platform-bridge",
      havingValue = "disabled",
      matchIfMissing = true)
  ProjectAccess localProjectAccess() {
    return new LocalProjectAccess();
  }

  // Формирует доступ из `bridge`, `store`.
  @Bean(initMethod = "restore", destroyMethod = "close")
  @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
      name = "blot.platform-bridge",
      havingValue = "stdio")
  MacProjectAccess macProjectAccess(
      MacPlatformBridge bridge,
      WorkspaceStore store,
      @Value("${blot.project-access-library:}") String library) {
    return new MacProjectAccess(bridge, store, library);
  }

  // Определяет результат `conversationLifecycle` по `records`, `memory`.
  @Bean
  ConversationLifecycle conversationLifecycle(
      Records records, MemoryService memory, CommandDispatcher commands, JsonCodec json) {
    var service = new ConversationLifecycle(records, memory);
    commands.register(
        "conversation.update",
        (tx, actor, command) -> {
          var payload = json.convert(command.payload(), ConversationChange.class);
          return service.change(
              tx,
              actor,
              payload.id(),
              command.expectedVersion(),
              payload.title(),
              payload.archived());
        });
    commands.register(
        "message.delete",
        (tx, actor, command) -> {
          service.deleteMessage(
              tx,
              actor,
              UUID.fromString((String) command.payload().get("id")),
              command.expectedVersion());
          return java.util.Map.of("deleted", true);
        });
    return service;
  }

  record ConversationChange(UUID id, String title, Boolean archived) {}

  // Формирует сертификаты из `secrets`.
  @Bean
  ProviderCertificateService providerCertificates(SecretStore secrets) {
    return new ProviderCertificateService(secrets, new PemCertificates());
  }

  // Определяет результат `gitPreparation` по `store`, `permissions`.
  @Bean
  GitPreparationService gitPreparation(
      WorkspaceStore store, PermissionService permissions, GitGateway git) {
    return new GitPreparationService(store, permissions, git);
  }

  // Определяет результат `statistics` по `store`.
  @Bean
  StatisticsService statistics(WorkspaceStore store) {
    return new StatisticsService(store);
  }

  record ProfileChange(UUID id, ProfileData data) {}
}
