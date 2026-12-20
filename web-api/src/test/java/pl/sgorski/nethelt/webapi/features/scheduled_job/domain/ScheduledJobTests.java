package pl.sgorski.nethelt.webapi.features.scheduled_job.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class ScheduledJobTests {

  @Test
  void id_shouldBeKebabCaseClassNameWithoutJobSuffix() {
    assertEquals("refresh-token-cleanup", new RefreshTokenCleanupJob().id());
  }

  @Test
  void resolvePlaceholders_shouldUsePropertyValue() {
    var environment = new MockEnvironment().withProperty("test.interval", "30s");

    var schedule = JobSchedule.fixedDelay("${test.interval}").resolvePlaceholders(environment);

    assertEquals("30s", schedule.expression());
    assertEquals(Duration.ofSeconds(30), schedule.delay());
  }

  private static class RefreshTokenCleanupJob implements ScheduledJob {
    @Override
    public JobSchedule schedule() {
      return JobSchedule.cron("0 0 * * * *");
    }

    @Override
    public void run() {}
  }
}
