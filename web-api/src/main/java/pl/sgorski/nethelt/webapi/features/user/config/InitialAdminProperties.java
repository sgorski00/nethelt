package pl.sgorski.nethelt.webapi.features.user.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "admin.initial")
public record InitialAdminProperties(String email, String password) {

  public boolean isConfigured() {
    return email != null && !email.isBlank();
  }
}
