package pl.sgorski.nethelt.webapi.exception.domain.user;

import pl.sgorski.nethelt.webapi.exception.application.NotAllowedException;

public final class OwnAdminRoleRemovalNotAllowedException extends NotAllowedException {
  public OwnAdminRoleRemovalNotAllowedException() {
    super("You cannot remove the admin role from yourself.");
  }
}
