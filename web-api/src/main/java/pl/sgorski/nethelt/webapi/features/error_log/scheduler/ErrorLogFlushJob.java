package pl.sgorski.nethelt.webapi.features.error_log.scheduler;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.error_log.logging.ErrorLogBuffer;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

@Slf4j
@Component
@RequiredArgsConstructor
public class ErrorLogFlushJob implements ScheduledJob {

  private final ErrorLogService errorLogService;
  private final ErrorLogBuffer errorLogBuffer;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.fixedDelay("${error-log.flush-interval}");
  }

  @Override
  public void run() {
    errorLogBuffer.runWithoutCapture(this::saveAndReportDropped);
  }

  @PreDestroy
  void saveRemainingErrorLogsOnShutdown() {
    run();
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
