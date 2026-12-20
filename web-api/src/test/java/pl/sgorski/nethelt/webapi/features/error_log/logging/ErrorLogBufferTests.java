package pl.sgorski.nethelt.webapi.features.error_log.logging;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import pl.sgorski.nethelt.webapi.features.error_log.config.ErrorLogProperties;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;

class ErrorLogBufferTests {

  private final ErrorLogBuffer buffer =
      new ErrorLogBuffer(new ErrorLogProperties(Duration.ofDays(30), 2));

  @Test
  void drain_shouldReturnAddedErrorLogsAndEmptyTheBuffer() {
    var first = errorLog("first");
    var second = errorLog("second");
    buffer.add(first);
    buffer.add(second);

    assertEquals(java.util.List.of(first, second), buffer.drain());
    assertTrue(buffer.drain().isEmpty());
  }

  @Test
  void add_shouldDropAndCountErrorLogs_whenBufferIsFull() {
    buffer.add(errorLog("first"));
    buffer.add(errorLog("second"));
    buffer.add(errorLog("third"));

    assertEquals(2, buffer.drain().size());
    assertEquals(1, buffer.takeDroppedCount());
    assertEquals(0, buffer.takeDroppedCount());
  }

  @Test
  void add_shouldIgnoreErrorLogs_whenRunWithoutCapture() {
    buffer.runWithoutCapture(() -> buffer.add(errorLog("ignored")));
    buffer.add(errorLog("captured"));

    var drained = buffer.drain();
    assertEquals(1, drained.size());
    assertEquals("captured", drained.getFirst().getMessage());
  }

  private static ErrorLog errorLog(String message) {
    return new ErrorLog(Instant.now(), "test.logger", message, null, null, null);
  }
}
