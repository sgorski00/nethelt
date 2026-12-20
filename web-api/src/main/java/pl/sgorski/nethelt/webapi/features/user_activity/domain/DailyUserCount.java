package pl.sgorski.nethelt.webapi.features.user_activity.domain;

import java.time.LocalDate;

public record DailyUserCount(LocalDate date, long count) {}
