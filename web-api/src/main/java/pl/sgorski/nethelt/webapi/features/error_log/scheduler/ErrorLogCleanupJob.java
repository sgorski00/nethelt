package pl.sgorski.nethelt.webapi.features.error_log.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;

@Slf4j
@Component
@RequiredArgsConstructor
public class ErrorLogCleanupJob {

  private final ErrorLogService errorLogService;

  @Scheduled(cron = "0 45 3 * * *")
  public void deleteExpiredErrorLogs() {
    try {
      log.debug("Starting cleanup of expired error logs...");
      var deleted = errorLogService.deleteExpiredErrorLogs();
      log.info("Error log cleanup completed, {} error logs deleted", deleted);
    } catch (Exception e) {
      log.error("Error during error log cleanup", e);
    }
  }
}
