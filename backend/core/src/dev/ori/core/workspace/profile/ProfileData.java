// Настраиваемый профиль агента Java v2. Содержит роль, инструкцию, параметры провайдера,
// инструменты и лимит ходов.

package dev.ori.core.workspace.profile;

import dev.ori.core.workspace.provider.ProviderSettingsData;
import java.util.List;

/** Роль остаётся данными; профиль может только сужать доступный роли набор инструментов. */
public record ProfileData(
    String role,
    String instruction,
    ProviderSettingsData settings,
    List<String> tools,
    int maxTurns) {
  // Собирает исходные данные для `ProfileData`, включая `role`, `instruction`, `settings`.
  public ProfileData {
    tools = tools == null ? null : java.util.List.copyOf(tools);
  }
}
