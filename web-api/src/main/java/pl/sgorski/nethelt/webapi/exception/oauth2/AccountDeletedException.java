package pl.sgorski.nethelt.webapi.exception.oauth2;

public final class AccountDeletedException extends RuntimeException {

  public AccountDeletedException() {
    super("This account has been deleted.");
  }
}
