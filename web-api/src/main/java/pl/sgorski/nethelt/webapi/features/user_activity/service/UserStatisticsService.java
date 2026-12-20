package pl.sgorski.nethelt.webapi.features.user_activity.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.user.repository.UserRepository;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.DailyUserCount;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.DailyUserStatistics;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.UserStatistics;
import pl.sgorski.nethelt.webapi.features.user_activity.repository.UserActivityDayRepository;

@Service
@RequiredArgsConstructor
public class UserStatisticsService {

  private final UserActivityDayRepository userActivityDayRepository;
  private final UserRepository userRepository;

  @Transactional(readOnly = true)
  public UserStatistics getStatistics(LocalDate from, LocalDate to) {
    var activePerDay =
        userActivityDayRepository.countActiveUsersPerDay(from, to).stream()
            .collect(Collectors.toMap(DailyUserCount::date, DailyUserCount::count));
    var newPerDay = countNewUsersPerDay(from, to);

    var days =
        from.datesUntil(to.plusDays(1))
            .map(
                date ->
                    new DailyUserStatistics(
                        date,
                        activePerDay.getOrDefault(date, 0L),
                        newPerDay.getOrDefault(date, 0L)))
            .toList();
    var newUsers = newPerDay.values().stream().mapToLong(Long::longValue).sum();
    var activeUsers = userActivityDayRepository.countActiveUsers(from, to);
    return new UserStatistics(from, to, activeUsers, newUsers, days);
  }

  private Map<LocalDate, Long> countNewUsersPerDay(LocalDate from, LocalDate to) {
    return userRepository.findCreationTimesBetween(startOf(from), startOf(to.plusDays(1))).stream()
        .map(createdAt -> LocalDate.ofInstant(createdAt, ZoneOffset.UTC))
        .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
  }

  private static Instant startOf(LocalDate date) {
    return date.atStartOfDay(ZoneOffset.UTC).toInstant();
  }
}
