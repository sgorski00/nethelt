package pl.sgorski.nethelt.webapi.exception.domain.auth;

import pl.sgorski.nethelt.webapi.exception.application.ValidationFailedException;

public final class PasswordValidationFailedException extends ValidationFailedException {
  public PasswordValidationFailedException(String cause) {
    super("Password validation failed: " + cause);
  }
}
