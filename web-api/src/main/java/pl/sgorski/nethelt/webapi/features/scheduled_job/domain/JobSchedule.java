package pl.sgorski.nethelt.webapi.features.scheduled_job.domain;

import java.time.Duration;
import org.springframework.core.env.PropertyResolver;
import org.springframework.format.datetime.standard.DurationFormatterUtils;

public record JobSchedule(ScheduleType type, String expression) {

  public static JobSchedule cron(String expression) {
    return new JobSchedule(ScheduleType.CRON, expression);
  }

  public static JobSchedule fixedDelay(String delay) {
    return new JobSchedule(ScheduleType.FIXED_DELAY, delay);
  }

  public JobSchedule resolvePlaceholders(PropertyResolver propertyResolver) {
    return new JobSchedule(type, propertyResolver.resolveRequiredPlaceholders(expression));
  }

  public Duration delay() {
    return DurationFormatterUtils.detectAndParse(expression);
  }
}
