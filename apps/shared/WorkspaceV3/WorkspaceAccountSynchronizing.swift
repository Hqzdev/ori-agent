// Позволяет интерфейсу запрашивать синхронизацию аккаунта через сервис рабочего пространства.

/// Account synchronization is separate from local commands and authentication.
@MainActor
protocol WorkspaceAccountSynchronizing {
    // Синхронизирует аккаунт.
    func synchronizeAccount() async throws
}
