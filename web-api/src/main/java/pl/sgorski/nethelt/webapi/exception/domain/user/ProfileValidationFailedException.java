package pl.sgorski.nethelt.webapi.exception.domain.user;

import pl.sgorski.nethelt.webapi.exception.application.ValidationFailedException;

public final class ProfileValidationFailedException extends ValidationFailedException {
  public ProfileValidationFailedException(String cause) {
    super("Profile validation failed: " + cause);
  }
}
