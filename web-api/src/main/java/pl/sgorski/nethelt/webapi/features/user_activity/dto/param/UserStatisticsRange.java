package pl.sgorski.nethelt.webapi.features.user_activity.dto.param;

import jakarta.validation.constraints.AssertTrue;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

/** Days {@code [from, to]} (UTC, both included). */
public record UserStatisticsRange(LocalDate from, LocalDate to) {

  public static final int DEFAULT_DAYS = 30;
  public static final int MAX_DAYS = 366;

  public UserStatisticsRange(
      @DateTimeFormat(iso = ISO.DATE) @Nullable LocalDate from,
      @DateTimeFormat(iso = ISO.DATE) @Nullable LocalDate to) {
    this.to = to != null ? to : LocalDate.now(ZoneOffset.UTC);
    this.from = from != null ? from : this.to.minusDays(DEFAULT_DAYS - 1);
  }

  @AssertTrue(message = "'from' cannot be after 'to'")
  public boolean isOrdered() {
    return !from.isAfter(to);
  }

  @AssertTrue(message = "Range cannot be longer than " + MAX_DAYS + " days")
  public boolean isNotTooLong() {
    return ChronoUnit.DAYS.between(from, to) < MAX_DAYS;
  }
}
