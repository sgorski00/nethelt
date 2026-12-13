package pl.sgorski.nethelt.webapi.features.quick_start.service;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStart;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStartStep;
import pl.sgorski.nethelt.webapi.features.quick_start.repository.QuickStartRepository;

@Service
@RequiredArgsConstructor
public class QuickStartService {

  private final QuickStartRepository quickStartRepository;

  public QuickStart getQuickStart(Long userId) {
    return quickStartRepository.findById(userId).orElseGet(() -> new QuickStart(userId));
  }

  @Transactional
  public QuickStart setHidden(Long userId, boolean hidden) {
    var quickStart = getQuickStart(userId);
    quickStart.setHidden(hidden);
    return quickStartRepository.save(quickStart);
  }

  @Transactional
  public QuickStart completeSteps(Long userId, Set<QuickStartStep> steps) {
    var quickStart = getQuickStart(userId);
    quickStart.completeSteps(steps);
    return quickStartRepository.save(quickStart);
  }
}
