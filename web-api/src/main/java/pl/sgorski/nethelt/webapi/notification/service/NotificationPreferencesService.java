package pl.sgorski.nethelt.webapi.notification.service;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.cache.CacheNames;
import pl.sgorski.nethelt.webapi.exception.notification.NotificationPreferencesNotFoundException;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationPreferences;
import pl.sgorski.nethelt.webapi.notification.repository.NotificationPreferencesRepository;

@Service
@RequiredArgsConstructor
public class NotificationPreferencesService {

  private final NotificationPreferencesRepository notificationPreferencesRepository;

  public NotificationPreferences getPreferences(Long userId) {
    return notificationPreferencesRepository
        .findByUserId(userId)
        .orElseThrow(NotificationPreferencesNotFoundException::new);
  }

  @Cacheable(cacheNames = CacheNames.NOTIFICATION_CHANNELS, key = "#p0")
  public Set<NotificationChannel> getEnabledChannels(Long userId) {
    return Set.copyOf(getPreferences(userId).getEnabledChannels());
  }

  @Transactional
  @CacheEvict(cacheNames = CacheNames.NOTIFICATION_CHANNELS, key = "#p0")
  public NotificationPreferences enableChannel(Long userId, NotificationChannel channel) {
    var preferences = getPreferences(userId);
    preferences.enableChannel(channel);
    return preferences;
  }

  @Transactional
  @CacheEvict(cacheNames = CacheNames.NOTIFICATION_CHANNELS, key = "#p0")
  public NotificationPreferences disableChannel(Long userId, NotificationChannel channel) {
    var preferences = getPreferences(userId);
    preferences.disableChannel(channel);
    return preferences;
  }
}
