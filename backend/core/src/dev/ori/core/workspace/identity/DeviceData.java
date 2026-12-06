// Данные доверенного устройства v2: имя, платформа и признак отзыва.

package dev.ori.core.workspace.identity;

public record DeviceData(String name, String platform, boolean revoked) {}
