package pl.sgorski.nethelt.webapi.features.auth.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.benmanes.caffeine.cache.Ticker;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.exception.domain.auth.LoginAttemptsExceededException;
import pl.sgorski.nethelt.webapi.features.auth.config.LoginAttemptsProperties;
import pl.sgorski.nethelt.webapi.features.auth.domain.LoginAttemptKey;

/**
 * Counts login attempts per email and client address, so failed logins from one address do not lock
 * the account owner out on another one. The window starts with the first attempt and is not
 * extended by the next ones.
 */
@Component
public class LoginAttemptLimiter {

  private static final int MAX_TRACKED_CLIENTS = 100_000;

  private final int maxFailedAttempts;
  private final Cache<LoginAttemptKey, Integer> attempts;

  @Autowired
  public LoginAttemptLimiter(LoginAttemptsProperties properties) {
    this(properties, Ticker.systemTicker());
  }

  LoginAttemptLimiter(LoginAttemptsProperties properties, Ticker ticker) {
    this.maxFailedAttempts = properties.maxFailed();
    this.attempts =
        Caffeine.newBuilder()
            .expireAfter(Expiry.<LoginAttemptKey, Integer>creating((_, _) -> properties.window()))
            .maximumSize(MAX_TRACKED_CLIENTS)
            .ticker(ticker)
            .build();
  }

  public void registerAttempt(String email, String clientAddress) {
    var key = LoginAttemptKey.of(email, clientAddress);
    if (attempts.asMap().merge(key, 1, Integer::sum) > maxFailedAttempts) {
      throw new LoginAttemptsExceededException(getTimeToWindowEnd(key));
    }
  }

  public void reset(String email, String clientAddress) {
    attempts.invalidate(LoginAttemptKey.of(email, clientAddress));
  }

  private Duration getTimeToWindowEnd(LoginAttemptKey key) {
    return attempts
        .policy()
        .expireVariably()
        .flatMap(expiration -> expiration.getExpiresAfter(key))
        .orElse(Duration.ZERO);
  }
}
