// Состояние бюджета v2: лимит, резерв, потраченные токены и признак неизвестного расхода.

package dev.ori.core.workspace.billing;

public record BudgetData(long limit, long reserved, long spent, boolean usageUnknown) {}
