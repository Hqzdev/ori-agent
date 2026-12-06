// Отправляет письма с кодами через SMTP. Читает конфигурацию отправителя и учётные данные из порта
// секретов.

package dev.ori.infrastructure.workspace.provider;

import dev.ori.application.ports.*;
import dev.ori.application.ports.EmailSender;
import dev.ori.application.ports.SecretStore;
import dev.ori.application.workspace.WorkspaceFailure;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.Properties;

public final class SmtpEmailSender implements EmailSender {
  private final SecretStore secrets;

  // Создаёт `SmtpEmailSender` с переданными зависимостями для выполнения его операций.
  public SmtpEmailSender(SecretStore secrets) {
    this.secrets = secrets;
  }

  // Отправляет код.
  public void sendCode(String email, String code, String purpose) {
    String host = required("smtp.host"),
        user = required("smtp.username"),
        password = required("smtp.password"),
        from = required("smtp.from");
    var props = new Properties();
    props.setProperty("mail.smtp.host", host);
    props.setProperty("mail.smtp.port", secrets.get("smtp.port").orElse("587"));
    props.setProperty("mail.smtp.auth", "true");
    boolean implicitTls = props.getProperty("mail.smtp.port").equals("465");
    props.setProperty("mail.smtp.ssl.enable", Boolean.toString(implicitTls));
    props.setProperty("mail.smtp.starttls.enable", Boolean.toString(!implicitTls));
    props.setProperty("mail.smtp.starttls.required", Boolean.toString(!implicitTls));
    props.setProperty("mail.smtp.ssl.checkserveridentity", "true");
    props.setProperty("mail.smtp.connectiontimeout", "10000");
    props.setProperty("mail.smtp.timeout", "10000");
    props.setProperty("mail.smtp.writetimeout", "10000");
    var session =
        Session.getInstance(
            props,
            new Authenticator() {
              // Возвращает результат операции `getPasswordAuthentication`.
              protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(user, password);
              }
            });
    try {
      var message = new MimeMessage(session);
      message.setFrom(new InternetAddress(from));
      message.setRecipient(Message.RecipientType.TO, new InternetAddress(email));
      message.setSubject(
          "Ori: "
              + (purpose.equals("delete")
                  ? "удаление аккаунта"
                  : purpose.equals("verify") ? "подтверждение почты" : "восстановление пароля"),
          "UTF-8");
      message.setText(
          "Ваш код: "
              + code
              + "\nКод действует 10 минут. Если вы не запрашивали код, проигнорируйте письмо.",
          "UTF-8");
      Transport.send(message);
    } catch (MessagingException e) {
      throw new WorkspaceFailure(
          503,
          "email_unavailable",
          "Не удалось отправить письмо. Проверьте настройки SMTP и повторите отправку");
    }
  }

  // Отбирает подходящие элементы для `required`.
  private String required(String key) {
    return secrets
        .get(key)
        .filter(s -> !s.isBlank())
        .orElseThrow(() -> new WorkspaceFailure(503, "smtp_unconfigured", "Настройте SMTP на Mac"));
  }
}
