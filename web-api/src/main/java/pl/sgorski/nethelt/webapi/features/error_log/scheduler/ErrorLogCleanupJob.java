package pl.sgorski.nethelt.webapi.features.error_log.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

@Slf4j
@Component
@RequiredArgsConstructor
public class ErrorLogCleanupJob implements ScheduledJob {

  private final ErrorLogService errorLogService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.cron("0 45 3 * * *");
  }

  @Override
  public void run() {
    try {
      log.debug("Starting cleanup of expired error logs...");
      var deleted = errorLogService.deleteExpiredErrorLogs();
      log.info("Error log cleanup completed, {} error logs deleted", deleted);
    } catch (Exception e) {
      log.error("Error during error log cleanup", e);
    }
  }
}
