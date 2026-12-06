package pl.sgorski.nethelt.webapi.exception.domain.user;

import pl.sgorski.nethelt.webapi.exception.application.AlreadyExistsException;
import pl.sgorski.nethelt.webapi.features.auth.oauth2.userinfo.AuthProvider;

public final class UserIdentityAlreadyExistsException extends AlreadyExistsException {
  public UserIdentityAlreadyExistsException(AuthProvider provider) {
    super("User already has an identity for provider: " + provider);
  }
}
