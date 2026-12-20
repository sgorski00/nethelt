package pl.sgorski.nethelt.webapi.features.discovery.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.discovery.service.DiscoveryScanTimeoutService;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscoveryScanTimeoutJob implements ScheduledJob {

  private final DiscoveryScanTimeoutService discoveryScanTimeoutService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.fixedDelay("${discovery.scan.timeout-check-interval}");
  }

  @Override
  public void run() {
    try {
      var scanIds = discoveryScanTimeoutService.findExpiredScanIds();
      log.debug("Timing out {} discovery scans", scanIds.size());
      scanIds.forEach(this::timeOut);
    } catch (Exception e) {
      log.error("Error during discovery scan timeout check", e);
    }
  }

  private void timeOut(Long scanId) {
    try {
      discoveryScanTimeoutService.timeOut(scanId);
    } catch (Exception e) {
      log.error("Failed to time out discovery scan with ID {}", scanId, e);
    }
  }
}
