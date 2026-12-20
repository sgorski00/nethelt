package pl.sgorski.nethelt.webapi.features.user_activity.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.DailyUserCount;
import pl.sgorski.nethelt.webapi.features.user_activity.domain.UserActivityDay;

public interface UserActivityDayRepository extends JpaRepository<UserActivityDay, Long> {

  @Modifying
  @Query(
      value =
          """
          INSERT INTO user_activity_days (user_id, activity_date)
          VALUES (:userId, :date)
          ON CONFLICT (user_id, activity_date) DO NOTHING
          """,
      nativeQuery = true)
  void insertIfAbsent(@Param("userId") Long userId, @Param("date") LocalDate date);

  @Query(
      """
      SELECT new pl.sgorski.nethelt.webapi.features.user_activity.domain.DailyUserCount(
               a.activityDate, COUNT(a))
      FROM UserActivityDay a
      WHERE a.activityDate BETWEEN :from AND :to
      GROUP BY a.activityDate
      """)
  List<DailyUserCount> countActiveUsersPerDay(
      @Param("from") LocalDate from, @Param("to") LocalDate to);

  @Query(
      """
      SELECT COUNT(DISTINCT a.user.id)
      FROM UserActivityDay a
      WHERE a.activityDate BETWEEN :from AND :to
      """)
  long countActiveUsers(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
