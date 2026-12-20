package pl.sgorski.nethelt.webapi.features.scheduled_job.dto.response;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobTrigger;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduleType;

public record ScheduledJobResponse(
    String id,
    ScheduleType scheduleType,
    String schedule,
    boolean running,
    @Nullable JobTrigger lastTrigger,
    @Nullable Instant lastStartedAt,
    @Nullable Instant lastFinishedAt) {}
