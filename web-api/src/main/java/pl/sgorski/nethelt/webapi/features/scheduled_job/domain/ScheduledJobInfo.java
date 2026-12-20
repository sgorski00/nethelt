package pl.sgorski.nethelt.webapi.features.scheduled_job.domain;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record ScheduledJobInfo(
    String id,
    JobSchedule schedule,
    boolean running,
    @Nullable JobTrigger lastTrigger,
    @Nullable Instant lastStartedAt,
    @Nullable Instant lastFinishedAt) {}
