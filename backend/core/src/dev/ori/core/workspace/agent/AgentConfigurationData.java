// Снимок настроек профиля при запуске сессии v2. Сохраняет версию профиля, параметры модели,
// инструменты и лимит ходов.

package dev.ori.core.workspace.agent;

import dev.ori.core.workspace.provider.ProviderSettingsData;
import java.util.*;

/** Неизменяемая конфигурация конкретной сессии; последующее редактирование профиля её не меняет. */
public record AgentConfigurationData(
    UUID profileId,
    long profileVersion,
    ProviderSettingsData settings,
    List<String> tools,
    int maxTurns) {
  // Собирает исходные данные для `AgentConfigurationData`, включая `profileId`, `profileVersion`,
  // `settings`.
  public AgentConfigurationData {
    tools = tools == null ? null : java.util.List.copyOf(tools);
  }
}
