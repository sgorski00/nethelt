package pl.sgorski.nethelt.webapi.features.error_log.service;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.exception.domain.error_log.ErrorLogNotFoundException;
import pl.sgorski.nethelt.webapi.features.error_log.config.ErrorLogProperties;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;
import pl.sgorski.nethelt.webapi.features.error_log.dto.command.ErrorLogFilterCommand;
import pl.sgorski.nethelt.webapi.features.error_log.logging.ErrorLogBuffer;
import pl.sgorski.nethelt.webapi.features.error_log.repository.ErrorLogRepository;

@Transactional
class ErrorLogServiceTests extends PostgresIntegrationTest {

  @Autowired private ErrorLogService errorLogService;
  @Autowired private ErrorLogBuffer errorLogBuffer;
  @Autowired private ErrorLogRepository errorLogRepository;
  @Autowired private ErrorLogProperties properties;
  @Autowired private EntityManager entityManager;

  @Test
  void saveBufferedErrorLogs_shouldSaveAllBufferedErrorLogs() {
    errorLogBuffer.drain();
    errorLogBuffer.add(
        new ErrorLog(
            Instant.now(),
            "service-save.logger",
            "Failed to send",
            "java.lang.RuntimeException: boom",
            "GET",
            "/api/networks"));

    var saved = errorLogService.saveBufferedErrorLogs();

    assertEquals(1, saved);
    var page =
        errorLogService.getErrorLogs(filter(null, null, "service-save"), PageRequest.of(0, 10));
    assertEquals(1, page.getTotalElements());
    var errorLog = page.getContent().getFirst();
    assertEquals("Failed to send", errorLog.getMessage());
    assertEquals("java.lang.RuntimeException: boom", errorLog.getStackTrace());
    assertEquals("GET", errorLog.getRequestMethod());
    assertEquals("/api/networks", errorLog.getRequestPath());
  }

  @Test
  void saveBufferedErrorLogs_shouldTruncateLongValues() {
    errorLogBuffer.drain();
    errorLogBuffer.add(
        new ErrorLog(
            Instant.now(),
            "truncate." + "a".repeat(400),
            "Long",
            null,
            "GET",
            "/" + "p".repeat(3000)));

    errorLogService.saveBufferedErrorLogs();
    entityManager.flush();

    var errorLog =
        errorLogService
            .getErrorLogs(filter(null, null, "truncate.aaa"), PageRequest.of(0, 1))
            .getContent()
            .getFirst();
    assertEquals(ErrorLog.MAX_LOGGER_LENGTH, errorLog.getLogger().length());
    assertEquals(ErrorLog.MAX_REQUEST_PATH_LENGTH, errorLog.getRequestPath().length());
  }

  @Test
  void getErrorLogs_shouldFilterByDateRange() {
    var now = Instant.now();
    persist("date-range.logger", "too old", now.minus(Duration.ofHours(3)));
    persist("date-range.logger", "in range", now.minus(Duration.ofHours(1)));
    persist("date-range.logger", "too new", now);

    var page =
        errorLogService.getErrorLogs(
            filter(now.minus(Duration.ofHours(2)), now.minus(Duration.ofMinutes(1)), "date-range"),
            PageRequest.of(0, 10));

    assertEquals(1, page.getTotalElements());
    assertEquals("in range", page.getContent().getFirst().getMessage());
  }

  @Test
  void getErrorLogs_shouldFindTextInMessageLoggerPathAndStackTrace_ignoringCase() {
    var now = Instant.now();
    persist(new ErrorLog(now, "a.logger", "Search-Text in message", null, null, null));
    persist(new ErrorLog(now, "search-text.logger", "other", null, null, null));
    persist(new ErrorLog(now, "b.logger", "other", null, "GET", "/api/search-text"));
    persist(new ErrorLog(now, "c.logger", "other", "at SEARCH-TEXT.Method", null, null));
    persist(new ErrorLog(now, "d.logger", "not matching", null, null, null));

    var page =
        errorLogService.getErrorLogs(filter(null, null, " search-text "), PageRequest.of(0, 10));

    assertEquals(4, page.getTotalElements());
  }

  @Test
  void getErrorLogs_shouldTreatLikeWildcardsAsText() {
    persist("wildcard.logger", "100% done", Instant.now());
    persist("wildcard.logger", "1000 done", Instant.now());

    var page = errorLogService.getErrorLogs(filter(null, null, "100%"), PageRequest.of(0, 10));

    assertEquals(1, page.getTotalElements());
  }

  @Test
  void getErrorLog_shouldThrow_whenNotFound() {
    assertThrows(
        ErrorLogNotFoundException.class, () -> errorLogService.getErrorLog(Long.MAX_VALUE));
  }

  @Test
  void deleteExpiredErrorLogs_shouldDeleteOnlyErrorLogsOlderThanRetention() {
    var now = Instant.now();
    var expired =
        persist("retention.logger", "expired", now.minus(properties.retention()).minusSeconds(60));
    var kept =
        persist("retention.logger", "kept", now.minus(properties.retention()).plusSeconds(60));

    var deleted = errorLogService.deleteExpiredErrorLogs();
    entityManager.clear();

    assertTrue(deleted >= 1);
    assertTrue(errorLogRepository.findById(expired.getId()).isEmpty());
    assertTrue(errorLogRepository.findById(kept.getId()).isPresent());
  }

  private ErrorLog persist(String logger, String message, Instant occurredAt) {
    return persist(new ErrorLog(occurredAt, logger, message, null, null, null));
  }

  private ErrorLog persist(ErrorLog errorLog) {
    entityManager.persist(errorLog);
    entityManager.flush();
    return errorLog;
  }

  private static ErrorLogFilterCommand filter(Instant from, Instant to, String search) {
    return new ErrorLogFilterCommand(from, to, search);
  }
}
