package pl.sgorski.nethelt.webapi.notification.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.user.domain.User;

@Getter
@Entity
@Table(name = "notifications")
@ToString(exclude = "user")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private NotificationType type;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String content;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(nullable = false)
  private Map<String, String> variables;

  @Nullable private Instant readAt;

  @CreationTimestamp private Instant createdAt;

  public Notification(User user, String title, String content) {
    this(user, NotificationType.GENERIC, title, content, Map.of());
  }

  public Notification(
      User user,
      NotificationType type,
      String title,
      String content,
      Map<String, String> variables) {
    this.user = user;
    this.type = type;
    this.title = title;
    this.content = content;
    this.variables = Map.copyOf(variables);
  }

  public void markAsRead() {
    if (!this.isRead()) {
      this.readAt = Instant.now();
    }
  }

  public boolean isRead() {
    return this.readAt != null;
  }
}
