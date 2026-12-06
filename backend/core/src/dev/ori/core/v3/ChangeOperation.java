// Различает запись новой версии и удаление при репликации.

package dev.ori.core.v3;

public enum ChangeOperation {
  UPSERT,
  DELETE
}
