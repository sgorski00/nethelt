package pl.sgorski.nethelt.webapi.exception.domain.scheduled_job;

import pl.sgorski.nethelt.webapi.exception.application.NotAllowedException;

public final class ScheduledJobAlreadyRunningException extends NotAllowedException {
  public ScheduledJobAlreadyRunningException(String jobId) {
    super("Scheduled job " + jobId + " is already running");
  }
}
