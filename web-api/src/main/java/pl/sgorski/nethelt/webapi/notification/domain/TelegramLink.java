package pl.sgorski.nethelt.webapi.notification.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.user.domain.User;

@Getter
@Entity
@Table(name = "telegram_links")
@ToString(exclude = {"user", "linkTokenHash"})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TelegramLink {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false, unique = true)
  private User user;

  @Nullable
  @Column(unique = true)
  private Long chatId;

  @Nullable
  @Column(length = 64, unique = true)
  private String linkTokenHash;

  @Nullable private Instant linkTokenExpiresAt;

  @Nullable private Instant linkedAt;

  public TelegramLink(User user) {
    this.user = user;
  }

  public boolean isLinked() {
    return chatId != null;
  }

  public void startLinking(String tokenHash, Instant expiresAt) {
    this.linkTokenHash = tokenHash;
    this.linkTokenExpiresAt = expiresAt;
  }

  public boolean isLinkTokenValid(Instant now) {
    return linkTokenHash != null && linkTokenExpiresAt != null && linkTokenExpiresAt.isAfter(now);
  }

  public void completeLinking(long chatId) {
    this.chatId = chatId;
    this.linkedAt = Instant.now();
    this.linkTokenHash = null;
    this.linkTokenExpiresAt = null;
  }

  public void unlink() {
    this.chatId = null;
    this.linkedAt = null;
    this.linkTokenHash = null;
    this.linkTokenExpiresAt = null;
  }
}
