package pl.sgorski.nethelt.webapi.exception.domain.auth;

import pl.sgorski.nethelt.webapi.exception.application.NotAllowedException;

public final class LocalPasswordNotAllowedException extends NotAllowedException {
  public LocalPasswordNotAllowedException(String message) {
    super(message);
  }
}
