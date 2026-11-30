// Различает резерв токенов, подтверждённый расход и расход с неизвестным итогом.

package dev.blot.core.v3;

public enum BudgetState {
  RESERVED,
  SETTLED,
  UNKNOWN
}
