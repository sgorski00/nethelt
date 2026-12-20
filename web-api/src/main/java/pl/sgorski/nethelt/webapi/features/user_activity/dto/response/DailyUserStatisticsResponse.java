package pl.sgorski.nethelt.webapi.features.user_activity.dto.response;

import java.time.LocalDate;

public record DailyUserStatisticsResponse(LocalDate date, long activeUsers, long newUsers) {}
