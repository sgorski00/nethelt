package pl.sgorski.nethelt.webapi.features.auth.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.auth.service.RefreshTokenService;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupJob implements ScheduledJob {

  private final RefreshTokenService refreshTokenService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.cron("0 0 */2 * * *");
  }

  @Override
  public void run() {
    try {
      log.debug("Starting cleanup of expired and revoked refresh tokens...");
      refreshTokenService.deleteInvalidTokens();
      log.info("Refresh token cleanup completed successfully");
    } catch (Exception e) {
      log.error("Error during refresh token cleanup", e);
    }
  }
}
