package pl.sgorski.nethelt.webapi.features.user_activity.domain;

import java.time.LocalDate;

public record DailyUserStatistics(LocalDate date, long activeUsers, long newUsers) {}
