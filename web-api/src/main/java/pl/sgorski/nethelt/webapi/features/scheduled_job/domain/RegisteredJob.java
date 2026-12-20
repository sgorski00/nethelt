package pl.sgorski.nethelt.webapi.features.scheduled_job.domain;

public record RegisteredJob(ScheduledJob job, JobSchedule schedule, ScheduledJobState state) {

  public ScheduledJobInfo toInfo(String jobId) {
    return state.toInfo(jobId, schedule);
  }
}
