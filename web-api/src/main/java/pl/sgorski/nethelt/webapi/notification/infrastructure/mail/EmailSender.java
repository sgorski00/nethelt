package pl.sgorski.nethelt.webapi.notification.infrastructure.mail;

public interface EmailSender {
  void send(EmailMessage message);
}
