package pl.sgorski.nethelt.webapi.features.scheduled_job.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mock.env.MockEnvironment;
import pl.sgorski.nethelt.webapi.exception.domain.scheduled_job.ScheduledJobAlreadyRunningException;
import pl.sgorski.nethelt.webapi.exception.domain.scheduled_job.ScheduledJobNotFoundException;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobTrigger;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduleType;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

class ScheduledJobServiceTests {

  private final MockEnvironment environment =
      new MockEnvironment().withProperty("test.interval", "1m");

  @Test
  void getJobs_shouldListJobsSortedByIdWithResolvedSchedule() {
    var service = service(new SyncTaskExecutor(), new SlowCleanupJob(), new CountingJob());

    var jobs = service.getJobs();

    assertEquals(List.of("counting", "slow-cleanup"), jobs.stream().map(j -> j.id()).toList());
    var counting = jobs.getFirst();
    assertEquals(ScheduleType.FIXED_DELAY, counting.schedule().type());
    assertEquals("1m", counting.schedule().expression());
    assertFalse(counting.running());
    assertNull(counting.lastStartedAt());
    assertNull(counting.lastTrigger());
  }

  @Test
  void runManually_shouldRunJobAndRecordLastRun() {
    var job = new CountingJob();
    var service = service(new SyncTaskExecutor(), job);

    service.runManually("counting");

    assertEquals(1, job.runs.get());
    var info = service.getJobs().getFirst();
    assertFalse(info.running());
    assertEquals(JobTrigger.MANUAL, info.lastTrigger());
    assertNotNull(info.lastStartedAt());
    assertNotNull(info.lastFinishedAt());
  }

  @Test
  void runManually_shouldThrowNotFound_whenJobDoesNotExist() {
    var service = service(new SyncTaskExecutor(), new CountingJob());

    assertThrows(ScheduledJobNotFoundException.class, () -> service.runManually("missing"));
  }

  @Test
  void runManually_shouldFinishRun_whenJobThrows() {
    var service = service(new SyncTaskExecutor(), new FailingJob());

    assertDoesNotThrow(() -> service.runManually("failing"));

    var info = service.getJobs().getFirst();
    assertFalse(info.running());
    assertNotNull(info.lastFinishedAt());
  }

  @Test
  void runOnSchedule_shouldRecordScheduleTrigger() {
    var job = new CountingJob();
    var service = service(new SyncTaskExecutor(), job);

    service.runOnSchedule("counting");

    assertEquals(1, job.runs.get());
    assertEquals(JobTrigger.SCHEDULE, service.getJobs().getFirst().lastTrigger());
  }

  @Test
  void runManually_shouldThrowConflict_whenJobIsAlreadyRunning() throws InterruptedException {
    var job = new SlowCleanupJob();
    var service = service(task -> Thread.ofVirtual().start(task), job);
    service.runManually("slow-cleanup");
    assertTrue(job.started.await(5, TimeUnit.SECONDS));

    assertThrows(
        ScheduledJobAlreadyRunningException.class, () -> service.runManually("slow-cleanup"));
    assertTrue(service.getJobs().getFirst().running());
    job.release.countDown();
  }

  @Test
  void runOnSchedule_shouldSkipRun_whenJobIsAlreadyRunning() throws InterruptedException {
    var job = new SlowCleanupJob();
    var service = service(task -> Thread.ofVirtual().start(task), job);
    service.runManually("slow-cleanup");
    assertTrue(job.started.await(5, TimeUnit.SECONDS));

    service.runOnSchedule("slow-cleanup");
    job.release.countDown();

    assertEquals(1, job.runs.get());
  }

  private ScheduledJobService service(TaskExecutor executor, ScheduledJob... jobs) {
    return new ScheduledJobService(List.of(jobs), environment, executor);
  }

  private static class CountingJob implements ScheduledJob {
    final AtomicInteger runs = new AtomicInteger();

    @Override
    public JobSchedule schedule() {
      return JobSchedule.fixedDelay("${test.interval}");
    }

    @Override
    public void run() {
      runs.incrementAndGet();
    }
  }

  private static class FailingJob implements ScheduledJob {
    @Override
    public JobSchedule schedule() {
      return JobSchedule.cron("0 0 * * * *");
    }

    @Override
    public void run() {
      throw new IllegalStateException("boom");
    }
  }

  private static class SlowCleanupJob implements ScheduledJob {
    final CountDownLatch started = new CountDownLatch(1);
    final CountDownLatch release = new CountDownLatch(1);
    final AtomicInteger runs = new AtomicInteger();

    @Override
    public JobSchedule schedule() {
      return JobSchedule.cron("0 0 * * * *");
    }

    @Override
    public void run() {
      runs.incrementAndGet();
      started.countDown();
      try {
        release.await(5, TimeUnit.SECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
  }
}
