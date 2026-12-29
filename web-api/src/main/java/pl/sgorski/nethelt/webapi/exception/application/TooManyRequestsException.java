package pl.sgorski.nethelt.webapi.exception.application;

import java.time.Duration;
import lombok.Getter;

@Getter
public class TooManyRequestsException extends RuntimeException {
  private final Duration retryAfter;

  public TooManyRequestsException(String message, Duration retryAfter) {
    super(message);
    this.retryAfter = retryAfter;
  }
}
