package pl.sgorski.nethelt.webapi.features.scheduled_job.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import pl.sgorski.nethelt.webapi.features.scheduled_job.service.ScheduledJobService;

@Configuration
@RequiredArgsConstructor
public class ScheduledJobSchedulingConfig implements SchedulingConfigurer {

  private final ScheduledJobService scheduledJobService;

  @Override
  public void configureTasks(ScheduledTaskRegistrar registrar) {
    for (var job : scheduledJobService.getJobs()) {
      Runnable runOnSchedule = () -> scheduledJobService.runOnSchedule(job.id());
      var schedule = job.schedule();
      switch (schedule.type()) {
        case CRON -> registrar.addCronTask(runOnSchedule, schedule.expression());
        case FIXED_DELAY -> registrar.addFixedDelayTask(runOnSchedule, schedule.delay());
      }
    }
  }
}
