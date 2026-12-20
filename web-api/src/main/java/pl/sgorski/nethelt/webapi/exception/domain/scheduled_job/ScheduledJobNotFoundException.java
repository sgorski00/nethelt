package pl.sgorski.nethelt.webapi.exception.domain.scheduled_job;

import pl.sgorski.nethelt.webapi.exception.application.NotFoundException;

public final class ScheduledJobNotFoundException extends NotFoundException {
  public ScheduledJobNotFoundException(String jobId) {
    super("Scheduled job " + jobId + " not found");
  }
}
