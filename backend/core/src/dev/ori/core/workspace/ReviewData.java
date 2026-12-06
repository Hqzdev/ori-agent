// Параметры и итог ревью v2. Хранит задачу, артефакт и его отпечаток, сессии автора и ревьюера,
// решение и замечания.

package dev.ori.core.workspace;

import java.util.UUID;

public record ReviewData(
    UUID taskId,
    UUID artifactId,
    String artifactHash,
    UUID authorSessionId,
    UUID reviewerSessionId,
    String decision,
    java.util.List<String> findings) {
  // Собирает исходные данные для `ReviewData`, включая `taskId`, `artifactId`, `artifactHash`.
  public ReviewData {
    findings = findings == null ? null : java.util.List.copyOf(findings);
  }
}
