package pl.sgorski.nethelt.webapi.features.user_activity.mapper;

import org.mapstruct.Mapper;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.DailyUserStatistics;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.UserStatistics;
import pl.sgorski.nethelt.webapi.features.user_activity.dto.response.DailyUserStatisticsResponse;
import pl.sgorski.nethelt.webapi.features.user_activity.dto.response.UserStatisticsResponse;

@Mapper(componentModel = "spring")
public interface UserStatisticsMapper {
  UserStatisticsResponse toResponse(UserStatistics statistics);

  DailyUserStatisticsResponse toResponse(DailyUserStatistics day);
}
