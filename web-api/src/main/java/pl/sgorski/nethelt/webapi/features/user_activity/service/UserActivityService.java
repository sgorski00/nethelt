package pl.sgorski.nethelt.webapi.features.user_activity.service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.user_activity.repository.UserActivityDayRepository;

@Service
@RequiredArgsConstructor
public class UserActivityService {

  private final UserActivityDayRepository userActivityDayRepository;

  @Transactional
  public void recordActivityToday(Long userId) {
    userActivityDayRepository.insertIfAbsent(userId, LocalDate.now(ZoneOffset.UTC));
  }
}
