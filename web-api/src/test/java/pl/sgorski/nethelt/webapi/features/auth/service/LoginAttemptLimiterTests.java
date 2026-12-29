package pl.sgorski.nethelt.webapi.features.auth.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import pl.sgorski.nethelt.webapi.exception.domain.auth.LoginAttemptsExceededException;
import pl.sgorski.nethelt.webapi.features.auth.config.LoginAttemptsProperties;

class LoginAttemptLimiterTests {

  private static final String EMAIL = "john.doe@example.com";
  private static final String ADDRESS = "203.0.113.10";
  private static final int MAX_FAILED = 3;
  private static final Duration WINDOW = Duration.ofMinutes(15);

  private final AtomicLong nanoTime = new AtomicLong();
  private final LoginAttemptLimiter limiter =
      new LoginAttemptLimiter(new LoginAttemptsProperties(MAX_FAILED, WINDOW), nanoTime::get);

  @Test
  void registerAttempt_shouldThrowWithTimeToWindowEnd_whenLimitIsReached() {
    reachLimit(EMAIL, ADDRESS);
    advanceTime(Duration.ofMinutes(5));

    var ex = assertLimited(EMAIL, ADDRESS);

    assertEquals(Duration.ofMinutes(10), ex.getRetryAfter());
    assertEquals("Too many failed login attempts. Try again in 10 minutes.", ex.getMessage());
  }

  @Test
  void registerAttempt_shouldAllowAgain_whenWindowEnds() {
    reachLimit(EMAIL, ADDRESS);
    advanceTime(WINDOW);

    reachLimit(EMAIL, ADDRESS);
    assertEquals(WINDOW, assertLimited(EMAIL, ADDRESS).getRetryAfter());
  }

  @Test
  void registerAttempt_shouldNotExtendWindow_whenAttemptIsRejected() {
    reachLimit(EMAIL, ADDRESS);
    advanceTime(WINDOW.minusSeconds(1));
    assertLimited(EMAIL, ADDRESS);
    advanceTime(Duration.ofSeconds(1));

    assertDoesNotThrow(() -> limiter.registerAttempt(EMAIL, ADDRESS));
  }

  @Test
  void reset_shouldClearCounter() {
    limiter.registerAttempt(EMAIL, ADDRESS);
    limiter.registerAttempt(EMAIL, ADDRESS);

    limiter.reset(EMAIL, ADDRESS);

    reachLimit(EMAIL, ADDRESS);
  }

  @Test
  void registerAttempt_shouldNotLimitOtherAddressOrEmail() {
    reachLimit(EMAIL, ADDRESS);

    assertDoesNotThrow(() -> limiter.registerAttempt(EMAIL, "203.0.113.11"));
    assertDoesNotThrow(() -> limiter.registerAttempt("other@example.com", ADDRESS));
  }

  @Test
  void registerAttempt_shouldCountIpv6NetworkAsOneClient() {
    reachLimit(EMAIL, "2001:db8:0:1::1");

    assertLimited(EMAIL, "2001:db8:0:1:ffff::2");
    assertDoesNotThrow(() -> limiter.registerAttempt(EMAIL, "2001:db8:0:2::1"));
  }

  private void reachLimit(String email, String address) {
    for (var i = 0; i < MAX_FAILED; i++) {
      assertDoesNotThrow(() -> limiter.registerAttempt(email, address));
    }
  }

  private LoginAttemptsExceededException assertLimited(String email, String address) {
    return assertThrows(
        LoginAttemptsExceededException.class, () -> limiter.registerAttempt(email, address));
  }

  private void advanceTime(Duration duration) {
    nanoTime.addAndGet(duration.toNanos());
  }
}
