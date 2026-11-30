// Различает запись новой версии и удаление при репликации.

package dev.blot.core.v3;

public enum ChangeOperation {
  UPSERT,
  DELETE
}
