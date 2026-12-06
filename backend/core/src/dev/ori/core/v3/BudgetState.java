// Различает резерв токенов, подтверждённый расход и расход с неизвестным итогом.

package dev.ori.core.v3;

public enum BudgetState {
  RESERVED,
  SETTLED,
  UNKNOWN
}
