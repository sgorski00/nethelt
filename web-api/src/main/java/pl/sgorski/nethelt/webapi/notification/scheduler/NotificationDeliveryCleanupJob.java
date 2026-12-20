package pl.sgorski.nethelt.webapi.notification.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;
import pl.sgorski.nethelt.webapi.notification.service.NotificationDeliveryService;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDeliveryCleanupJob implements ScheduledJob {

  private final NotificationDeliveryService notificationDeliveryService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.cron("0 30 3 * * *");
  }

  @Override
  public void run() {
    try {
      log.debug("Starting cleanup of finished notification deliveries...");
      var deleted = notificationDeliveryService.deleteFinishedDeliveries();
      log.info("Notification delivery cleanup completed, {} deliveries deleted", deleted);
    } catch (Exception e) {
      log.error("Error during notification delivery cleanup", e);
    }
  }
}
