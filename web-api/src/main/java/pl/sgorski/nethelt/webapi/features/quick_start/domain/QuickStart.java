package pl.sgorski.nethelt.webapi.features.quick_start.domain;

import jakarta.persistence.*;
import java.util.EnumSet;
import java.util.Set;
import lombok.*;

@Getter
@Entity
@Table(name = "quick_starts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuickStart {

  @Id
  @Column(name = "user_id")
  private Long userId;

  @Setter
  @Column(name = "hidden", nullable = false)
  private boolean hidden;

  @Column(name = "step", nullable = false)
  @Enumerated(EnumType.STRING)
  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "quick_start_completed_steps",
      joinColumns = @JoinColumn(name = "user_id", nullable = false))
  private final Set<QuickStartStep> completedSteps = EnumSet.noneOf(QuickStartStep.class);

  public QuickStart(Long userId) {
    this.userId = userId;
  }

  public void completeSteps(Set<QuickStartStep> steps) {
    completedSteps.addAll(steps);
  }
}
