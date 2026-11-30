// Отличает предложенную запись памяти от активной и удалённой.

package dev.blot.core.v3;

public enum MemoryState {
  CANDIDATE,
  ACTIVE,
  DELETED
}
