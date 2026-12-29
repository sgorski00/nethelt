package pl.sgorski.nethelt.webapi.features.auth.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "auth.login-attempts")
public record LoginAttemptsProperties(int maxFailed, Duration window) {}
