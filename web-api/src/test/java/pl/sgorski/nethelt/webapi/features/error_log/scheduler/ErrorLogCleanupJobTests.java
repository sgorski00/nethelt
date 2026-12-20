package pl.sgorski.nethelt.webapi.features.error_log.scheduler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;

@ExtendWith(MockitoExtension.class)
class ErrorLogCleanupJobTests {

  @Mock private ErrorLogService errorLogService;
  @InjectMocks private ErrorLogCleanupJob errorLogCleanupJob;

  @Test
  void task_shouldDeleteExpiredErrorLogs() {
    assertDoesNotThrow(() -> errorLogCleanupJob.deleteExpiredErrorLogs());
    verify(errorLogService).deleteExpiredErrorLogs();
  }

  @Test
  void task_shouldNotThrow_whenServiceThrows() {
    when(errorLogService.deleteExpiredErrorLogs()).thenThrow(new RuntimeException("DB down"));

    assertDoesNotThrow(() -> errorLogCleanupJob.deleteExpiredErrorLogs());
  }
}
