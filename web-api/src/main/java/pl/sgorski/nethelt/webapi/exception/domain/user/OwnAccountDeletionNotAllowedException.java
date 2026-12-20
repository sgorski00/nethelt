package pl.sgorski.nethelt.webapi.exception.domain.user;

import pl.sgorski.nethelt.webapi.exception.application.NotAllowedException;

public final class OwnAccountDeletionNotAllowedException extends NotAllowedException {
  public OwnAccountDeletionNotAllowedException() {
    super("You cannot delete your own account.");
  }
}
