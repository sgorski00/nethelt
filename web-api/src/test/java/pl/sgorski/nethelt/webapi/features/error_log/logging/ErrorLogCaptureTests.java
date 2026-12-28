package pl.sgorski.nethelt.webapi.features.error_log.logging;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.error_log.dto.command.ErrorLogFilterCommand;
import pl.sgorski.nethelt.webapi.features.error_log.repository.ErrorLogRepository;
import pl.sgorski.nethelt.webapi.features.error_log.scheduler.ErrorLogFlushJob;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;

class ErrorLogCaptureTests extends PostgresIntegrationTest {

  private static final String LOGGER_NAME = "error-log-capture.test";

  @Autowired private ErrorLogAppenderRegistrar errorLogAppenderRegistrar;
  @Autowired private ErrorLogFlushJob errorLogFlushJob;
  @Autowired private ErrorLogService errorLogService;
  @Autowired private ErrorLogRepository errorLogRepository;

  // starting another Spring context resets Logback, which drops the appender of a cached context
  @BeforeEach
  void reattachAppender() {
    errorLogAppenderRegistrar.detach();
    errorLogAppenderRegistrar.attach();
  }

  @AfterEach
  void tearDown() {
    RequestContextHolder.resetRequestAttributes();
    errorLogService
        .getErrorLogs(new ErrorLogFilterCommand(null, null, LOGGER_NAME), PageRequest.of(0, 100))
        .forEach(errorLogRepository::delete);
  }

  @Test
  void errorLoggedDuringRequest_shouldBeSavedWithRequestPath() {
    var request = new MockHttpServletRequest("DELETE", "/api/networks/7");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    var logger = LoggerFactory.getLogger(LOGGER_NAME);

    logger.error("Failed to delete network {}", 7, new IllegalStateException("constraint"));
    logger.warn("Only a warning");
    errorLogFlushJob.run();

    var errorLogs =
        errorLogService
            .getErrorLogs(new ErrorLogFilterCommand(null, null, LOGGER_NAME), PageRequest.of(0, 10))
            .getContent();
    assertEquals(1, errorLogs.size());
    var errorLog = errorLogs.getFirst();
    assertEquals("Failed to delete network 7", errorLog.getMessage());
    assertEquals("DELETE", errorLog.getRequestMethod());
    assertEquals("/api/networks/7", errorLog.getRequestPath());
    assertNotNull(errorLog.getStackTrace());
    assertTrue(errorLog.getStackTrace().contains("IllegalStateException: constraint"));
  }
}
