// Параметры модели для локальной сессии v2: идентификатор модели, предел входных и выходных токенов
// и бюджет запуска.

package dev.blot.core.workspace.provider;

public record ProviderSettingsData(
    String model, int contextTokens, int outputTokens, long runTokenBudget) {}
