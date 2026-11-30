// Показывает, ожидает ли изменение подтверждения, принято ли оно или возник конфликт.

package dev.blot.core.v3;

public enum ReplicationState {
  PENDING,
  ACKNOWLEDGED,
  CONFLICT
}
