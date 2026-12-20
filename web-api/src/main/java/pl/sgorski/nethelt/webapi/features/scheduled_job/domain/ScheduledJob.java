package pl.sgorski.nethelt.webapi.features.scheduled_job.domain;

import org.springframework.util.ClassUtils;

public interface ScheduledJob {

  JobSchedule schedule();

  void run();

  default String id() {
    var className = ClassUtils.getUserClass(this).getSimpleName();
    var withoutSuffix =
        className.endsWith("Job") ? className.substring(0, className.length() - 3) : className;
    return withoutSuffix.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase();
  }
}
