// Порт проверки сертификата. Адаптер возвращает сведения, по которым пользователь может подтвердить
// доверие к выбранному PEM.

package dev.ori.application.ports;

import java.util.List;

public interface CertificateInspector {
  record CertificateInfo(String subject, String issuer, String sha256, String notAfter) {}

  // Читает данные сертификата и возвращает сведения, которые нужны для проверки.
  List<CertificateInfo> inspect(String pem);
}
