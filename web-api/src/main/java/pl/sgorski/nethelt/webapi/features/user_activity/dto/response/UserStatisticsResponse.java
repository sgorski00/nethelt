package pl.sgorski.nethelt.webapi.features.user_activity.dto.response;

import java.time.LocalDate;
import java.util.List;

public record UserStatisticsResponse(
    LocalDate from,
    LocalDate to,
    long activeUsers,
    long newUsers,
    List<DailyUserStatisticsResponse> days) {}
