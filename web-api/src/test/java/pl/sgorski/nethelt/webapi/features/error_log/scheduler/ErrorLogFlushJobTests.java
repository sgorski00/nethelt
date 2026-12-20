package pl.sgorski.nethelt.webapi.features.error_log.scheduler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import pl.sgorski.nethelt.webapi.features.error_log.config.ErrorLogProperties;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;
import pl.sgorski.nethelt.webapi.features.error_log.logging.ErrorLogBuffer;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;

class ErrorLogFlushJobTests {

  private final ErrorLogService errorLogService = mock(ErrorLogService.class);
  private final ErrorLogBuffer buffer =
      new ErrorLogBuffer(new ErrorLogProperties(Duration.ofDays(30), 10));
  private final ErrorLogFlushJob job = new ErrorLogFlushJob(errorLogService, buffer);

  @Test
  void task_shouldNotThrow_whenServiceThrows() {
    when(errorLogService.saveBufferedErrorLogs()).thenThrow(new RuntimeException("DB down"));

    assertDoesNotThrow(job::saveBufferedErrorLogs);
  }

  @Test
  void task_shouldNotCaptureErrorsLoggedWhileSaving() {
    when(errorLogService.saveBufferedErrorLogs())
        .thenAnswer(
            _ -> {
              buffer.add(
                  new ErrorLog(Instant.now(), "org.hibernate", "insert failed", null, null, null));
              return 0;
            });

    job.saveBufferedErrorLogs();

    assertTrue(buffer.drain().isEmpty());
  }
}
