package pl.sgorski.nethelt.webapi.features.error_log.scheduler;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.error_log.logging.ErrorLogBuffer;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;

@Slf4j
@Component
@RequiredArgsConstructor
public class ErrorLogFlushJob {

  private final ErrorLogService errorLogService;
  private final ErrorLogBuffer errorLogBuffer;

  @Scheduled(fixedDelayString = "${error-log.flush-interval}")
  public void saveBufferedErrorLogs() {
    errorLogBuffer.runWithoutCapture(this::saveAndReportDropped);
  }

  @PreDestroy
  void saveRemainingErrorLogsOnShutdown() {
    saveBufferedErrorLogs();
  }

  private void saveAndReportDropped() {
    try {
      var saved = errorLogService.saveBufferedErrorLogs();
      if (saved > 0) {
        log.debug("Saved {} error logs", saved);
      }
    } catch (Exception e) {
      log.warn("Failed to save buffered error logs, they are lost: {}", e.getMessage());
    }
    var dropped = errorLogBuffer.takeDroppedCount();
    if (dropped > 0) {
      log.warn("Error log buffer was full, {} error logs were not saved", dropped);
    }
  }
}
