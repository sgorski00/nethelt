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
public class NotificationDeliveryRetryJob implements ScheduledJob {

  private final NotificationDeliveryService notificationDeliveryService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.fixedDelay("${notification.delivery.retry-interval}");
  }

  @Override
  public void run() {
    try {
      notificationDeliveryService.retryFailedDeliveries();
    } catch (Exception e) {
      log.error("Error during notification delivery retry", e);
    }
  }
}
