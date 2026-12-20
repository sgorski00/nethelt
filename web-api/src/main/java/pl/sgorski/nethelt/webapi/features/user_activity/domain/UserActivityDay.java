package pl.sgorski.nethelt.webapi.features.user_activity.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;
import pl.sgorski.nethelt.webapi.features.user.domain.User;

@Getter
@Entity
@Table(
    name = "user_activity_days",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "activity_date"}))
@ToString(exclude = "user")
@EqualsAndHashCode(exclude = "user")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserActivityDay {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(nullable = false)
  private LocalDate activityDate;

  public UserActivityDay(User user, LocalDate activityDate) {
    this.user = user;
    this.activityDate = activityDate;
  }
}
