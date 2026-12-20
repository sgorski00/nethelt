package pl.sgorski.nethelt.webapi.features.scheduled_job.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJobInfo;
import pl.sgorski.nethelt.webapi.features.scheduled_job.dto.response.ScheduledJobResponse;

@Mapper(componentModel = "spring")
public interface ScheduledJobMapper {
  @Mapping(target = "scheduleType", source = "schedule.type")
  @Mapping(target = "schedule", source = "schedule.expression")
  ScheduledJobResponse toResponse(ScheduledJobInfo info);
}
