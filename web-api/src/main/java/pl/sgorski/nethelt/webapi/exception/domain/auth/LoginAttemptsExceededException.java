package pl.sgorski.nethelt.webapi.exception.domain.auth;

import java.time.Duration;
import pl.sgorski.nethelt.webapi.exception.application.TooManyRequestsException;

public final class LoginAttemptsExceededException extends TooManyRequestsException {
  public LoginAttemptsExceededException(Duration retryAfter) {
    super(
        "Too many failed login attempts. Try again in " + formatMinutes(retryAfter) + ".",
        retryAfter);
  }

  private static String formatMinutes(Duration duration) {
    var minutes = Math.max(1, Math.ceilDiv(duration.toSeconds(), 60));
    return minutes == 1 ? "1 minute" : minutes + " minutes";
  }
}
