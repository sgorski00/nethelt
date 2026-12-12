package pl.sgorski.nethelt.webapi.features.alert_rule.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/** One period in which a rule was firing; open until it resolves. */
@Entity
@Getter
@Table(name = "alerts")
@EqualsAndHashCode(exclude = "rule")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Alert {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "rule_id", nullable = false)
  private AlertRule rule;

  @Column(nullable = false)
  private Instant firedAt;

  @Column @Nullable private Instant resolvedAt;

  @Column @Nullable private Double value;

  public Alert(AlertRule rule, Instant firedAt, @Nullable Double value) {
    this.rule = rule;
    this.firedAt = firedAt;
    this.value = value;
  }

  public void resolve(Instant resolvedAt) {
    this.resolvedAt = resolvedAt;
  }
}
