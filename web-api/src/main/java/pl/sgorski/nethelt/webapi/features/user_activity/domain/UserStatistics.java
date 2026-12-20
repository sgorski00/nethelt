package pl.sgorski.nethelt.webapi.features.user_activity.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * Users of the days {@code [from, to]}. {@code activeUsers} counts every user once, even if active
 * on many days, so it is not the sum of the daily values.
 */
public record UserStatistics(
    LocalDate from,
    LocalDate to,
    long activeUsers,
    long newUsers,
    List<DailyUserStatistics> days) {}
