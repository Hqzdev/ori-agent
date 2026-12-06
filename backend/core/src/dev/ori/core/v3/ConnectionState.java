// Показывает доступность подключения и причины, по которым оно сейчас не готово.

package dev.ori.core.v3;

public enum ConnectionState {
  DISCONNECTED,
  CONNECTING,
  CONNECTED,
  EXPIRED,
  ERROR
}
