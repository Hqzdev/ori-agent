// Определяет, пропускать ли пропущенные сроки или создавать отложенные запуски.

package dev.blot.core.v3;

public enum MissedRunPolicy {
  COALESCE,
  SKIP,
  CATCH_UP
}
