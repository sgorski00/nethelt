package pl.sgorski.nethelt.webapi.features.scheduled_job.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.PropertyResolver;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import pl.sgorski.nethelt.webapi.exception.domain.scheduled_job.ScheduledJobAlreadyRunningException;
import pl.sgorski.nethelt.webapi.exception.domain.scheduled_job.ScheduledJobNotFoundException;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobTrigger;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.RegisteredJob;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJobInfo;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJobState;

@Slf4j
@Service
public class ScheduledJobService {

  private final Map<String, RegisteredJob> jobsById = new LinkedHashMap<>();
  private final TaskExecutor taskExecutor;

  public ScheduledJobService(
      List<ScheduledJob> jobs,
      PropertyResolver propertyResolver,
      @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor) {
    this.taskExecutor = taskExecutor;
    jobs.stream()
        .sorted(Comparator.comparing(ScheduledJob::id))
        .forEach(
            job ->
                jobsById.put(
                    job.id(),
                    new RegisteredJob(
                        job,
                        job.schedule().resolvePlaceholders(propertyResolver),
                        new ScheduledJobState())));
  }

  public List<ScheduledJobInfo> getJobs() {
    return jobsById.entrySet().stream()
        .map(entry -> entry.getValue().toInfo(entry.getKey()))
        .toList();
  }

  public void runManually(String jobId) {
    var job = findJob(jobId);
    if (!job.state().tryStart(JobTrigger.MANUAL, Instant.now())) {
      throw new ScheduledJobAlreadyRunningException(jobId);
    }
    log.info("Scheduled job {} started manually", jobId);
    try {
      taskExecutor.execute(() -> runStarted(jobId, job));
    } catch (RuntimeException e) {
      job.state().finish(Instant.now());
      throw e;
    }
  }

  public void runOnSchedule(String jobId) {
    var job = findJob(jobId);
    if (!job.state().tryStart(JobTrigger.SCHEDULE, Instant.now())) {
      log.info("Scheduled job {} is still running, skipping this run", jobId);
      return;
    }
    runStarted(jobId, job);
  }

  private void runStarted(String jobId, RegisteredJob job) {
    try {
      job.job().run();
    } catch (Exception e) {
      log.error("Scheduled job {} failed", jobId, e);
    } finally {
      job.state().finish(Instant.now());
    }
  }

  private RegisteredJob findJob(String jobId) {
    var job = jobsById.get(jobId);
    if (job == null) {
      throw new ScheduledJobNotFoundException(jobId);
    }
    return job;
  }
}
