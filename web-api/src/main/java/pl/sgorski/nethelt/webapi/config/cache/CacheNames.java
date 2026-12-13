package pl.sgorski.nethelt.webapi.config.cache;

import java.time.Duration;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CacheNames {

  public static final String AGENT_PRINCIPALS = "agent-principals";
  public static final String AGENT_MONITORING_TASKS = "agent-monitoring-tasks";
  public static final String NOTIFICATION_CHANNELS = "notification-channels";

  public static final List<CacheSpec> SPECS =
      List.of(
          new CacheSpec(AGENT_PRINCIPALS, Duration.ofMinutes(10), 10_000),
          new CacheSpec(AGENT_MONITORING_TASKS, Duration.ofMinutes(10), 10_000),
          new CacheSpec(NOTIFICATION_CHANNELS, Duration.ofMinutes(30), 10_000));
}
