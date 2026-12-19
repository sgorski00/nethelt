package pl.sgorski.nethelt.webapi.exception.notification;

public final class TelegramLinkInvalidException extends RuntimeException {
  public TelegramLinkInvalidException() {
    super("Telegram link code is invalid or expired");
  }
}
