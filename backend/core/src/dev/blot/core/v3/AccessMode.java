// Различает наблюдение, запрос подтверждения и работу в доверенной области.

package dev.blot.core.v3;

public enum AccessMode {
  OBSERVE,
  ASK_FIRST,
  TRUSTED_SCOPE
}
