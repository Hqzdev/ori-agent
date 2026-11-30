// Описывает состояние доверия между устройствами, от заявки до отзыва или истечения.

package dev.blot.core.v3;

public enum TrustState {
  PENDING,
  TRUSTED,
  REVOKED,
  EXPIRED
}
