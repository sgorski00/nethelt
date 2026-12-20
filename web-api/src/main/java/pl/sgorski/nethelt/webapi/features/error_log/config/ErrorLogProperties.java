package pl.sgorski.nethelt.webapi.features.error_log.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "error-log")
public record ErrorLogProperties(Duration retention, int bufferSize) {}
