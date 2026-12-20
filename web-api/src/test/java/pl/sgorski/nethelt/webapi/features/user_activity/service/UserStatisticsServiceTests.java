package pl.sgorski.nethelt.webapi.features.user_activity.service;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.DailyUserStatistics;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.UserActivityDay;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

/** Uses days far in the past, so users created by other tests are not counted. */
@Transactional
class UserStatisticsServiceTests extends PostgresIntegrationTest {

  private static final LocalDate DAY_1 = LocalDate.parse("2020-03-01");
  private static final LocalDate DAY_2 = DAY_1.plusDays(1);
  private static final LocalDate DAY_3 = DAY_1.plusDays(2);

  @Autowired private UserStatisticsService userStatisticsService;
  @Autowired private UserActivityService userActivityService;
  @Autowired private EntityManager entityManager;

  @Test
  void getStatistics_shouldCountActiveAndNewUsersPerDay() {
    var alice = createUser("stats-alice@example.com", "2020-03-01T23:59:59Z");
    var bob = createUser("stats-bob@example.com", "2020-03-03T00:00:00Z");
    var carol = createUser("stats-carol@example.com", "2020-02-15T10:00:00Z");
    createUser("stats-outside@example.com", "2020-03-04T00:00:00Z");
    recordActivity(alice, DAY_1, DAY_3);
    recordActivity(bob, DAY_3);
    recordActivity(carol, DAY_1, DAY_3, DAY_3.plusDays(1));

    var statistics = userStatisticsService.getStatistics(DAY_1, DAY_3);

    assertEquals(DAY_1, statistics.from());
    assertEquals(DAY_3, statistics.to());
    assertEquals(3, statistics.activeUsers());
    assertEquals(2, statistics.newUsers());
    assertEquals(
        List.of(
            new DailyUserStatistics(DAY_1, 2, 1),
            new DailyUserStatistics(DAY_2, 0, 0),
            new DailyUserStatistics(DAY_3, 3, 1)),
        statistics.days());
  }

  @Test
  void getStatistics_shouldReturnOneEmptyDay_whenRangeIsOneDayWithoutUsers() {
    var statistics = userStatisticsService.getStatistics(DAY_2, DAY_2);

    assertEquals(0, statistics.activeUsers());
    assertEquals(0, statistics.newUsers());
    assertEquals(List.of(new DailyUserStatistics(DAY_2, 0, 0)), statistics.days());
  }

  @Test
  void recordActivityToday_shouldStoreTheDayOnce_whenUserIsActiveManyTimes() {
    var user = createUser("stats-today@example.com", "2020-03-01T10:00:00Z");
    var today = LocalDate.now(ZoneOffset.UTC);

    userActivityService.recordActivityToday(user.getId());
    userActivityService.recordActivityToday(user.getId());

    assertEquals(
        1L,
        entityManager
            .createQuery(
                "SELECT COUNT(a) FROM UserActivityDay a"
                    + " WHERE a.user.id = :userId AND a.activityDate = :today",
                Long.class)
            .setParameter("userId", user.getId())
            .setParameter("today", today)
            .getSingleResult());
  }

  private User createUser(String email, String createdAt) {
    var user = TestUserFactory.createLocalUser(email);
    entityManager.persist(user);
    entityManager.flush();
    entityManager
        .createNativeQuery("UPDATE users SET created_at = :createdAt WHERE id = :id")
        .setParameter("createdAt", Instant.parse(createdAt))
        .setParameter("id", user.getId())
        .executeUpdate();
    return user;
  }

  private void recordActivity(User user, LocalDate... days) {
    for (var day : days) {
      entityManager.persist(new UserActivityDay(user, day));
    }
    entityManager.flush();
  }
}
