package pl.sgorski.nethelt.webapi.exception.domain.user;

import pl.sgorski.nethelt.webapi.exception.application.AlreadyExistsException;

public final class ActiveAccountEmailConflictException extends AlreadyExistsException {
  public ActiveAccountEmailConflictException() {
    super("Another active account already uses this email.");
  }
}
