// Переводит активность агента в состояние, которое может показать персонаж интерфейса.

package dev.blot.core.v3;

public enum PetState {
  IDLE,
  THINKING,
  WORKING,
  WAITING_USER,
  PAUSED,
  SUCCESS,
  ERROR,
  DISCONNECTED
}
