package pl.sgorski.nethelt.webapi.features.scheduled_job.domain;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public class ScheduledJobState {

  private boolean running;
  private @Nullable JobTrigger lastTrigger;
  private @Nullable Instant lastStartedAt;
  private @Nullable Instant lastFinishedAt;

  public synchronized boolean tryStart(JobTrigger trigger, Instant now) {
    if (running) {
      return false;
    }
    running = true;
    lastTrigger = trigger;
    lastStartedAt = now;
    lastFinishedAt = null;
    return true;
  }

  public synchronized void finish(Instant now) {
    running = false;
    lastFinishedAt = now;
  }

  public synchronized ScheduledJobInfo toInfo(String jobId, JobSchedule schedule) {
    return new ScheduledJobInfo(
        jobId, schedule, running, lastTrigger, lastStartedAt, lastFinishedAt);
  }
}
