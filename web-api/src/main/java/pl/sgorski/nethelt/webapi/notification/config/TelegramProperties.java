package pl.sgorski.nethelt.webapi.notification.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "telegram")
public record TelegramProperties(
    String botUsername, String webhookSecret, Duration linkTokenExpiration) {

  public boolean isConfigured() {
    return !botUsername.isBlank();
  }
}
