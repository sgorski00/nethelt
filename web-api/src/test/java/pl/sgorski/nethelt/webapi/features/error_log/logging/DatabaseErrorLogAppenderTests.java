package pl.sgorski.nethelt.webapi.features.error_log.logging;

import static org.junit.jupiter.api.Assertions.*;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pl.sgorski.nethelt.webapi.features.error_log.config.ErrorLogProperties;

class DatabaseErrorLogAppenderTests {

  private final LoggerContext context = new LoggerContext();
  private final ErrorLogBuffer buffer =
      new ErrorLogBuffer(new ErrorLogProperties(Duration.ofDays(30), 10));
  private final DatabaseErrorLogAppender appender = new DatabaseErrorLogAppender(buffer);

  @BeforeEach
  void setUp() {
    appender.setContext(context);
    appender.start();
  }

  @AfterEach
  void tearDown() {
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  void append_shouldBufferErrorWithStackTrace() {
    appender.doAppend(
        event(Level.ERROR, "Failed to save {}", new IllegalStateException("db down"), "device"));

    var errorLog = buffer.drain().getFirst();
    assertEquals("test.logger", errorLog.getLogger());
    assertEquals("Failed to save device", errorLog.getMessage());
    assertNotNull(errorLog.getStackTrace());
    assertTrue(errorLog.getStackTrace().contains("java.lang.IllegalStateException: db down"));
    assertNull(errorLog.getRequestMethod());
    assertNull(errorLog.getRequestPath());
  }

  @Test
  void append_shouldBufferRequestPath_whenLoggedDuringRequest() {
    var request = new MockHttpServletRequest("POST", "/api/networks/1/devices");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    appender.doAppend(event(Level.ERROR, "Request failed", null));

    var errorLog = buffer.drain().getFirst();
    assertEquals("POST", errorLog.getRequestMethod());
    assertEquals("/api/networks/1/devices", errorLog.getRequestPath());
    assertNull(errorLog.getStackTrace());
  }

  @Test
  void append_shouldIgnoreEventsBelowError() {
    appender.doAppend(event(Level.WARN, "Just a warning", null));
    appender.doAppend(event(Level.INFO, "Just info", null));

    assertTrue(buffer.drain().isEmpty());
  }

  private LoggingEvent event(Level level, String message, Throwable throwable, Object... args) {
    var logger = context.getLogger("test.logger");
    return new LoggingEvent(
        DatabaseErrorLogAppenderTests.class.getName(), logger, level, message, throwable, args);
  }
}
