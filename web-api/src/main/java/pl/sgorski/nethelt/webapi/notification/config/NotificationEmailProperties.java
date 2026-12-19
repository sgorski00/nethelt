package pl.sgorski.nethelt.webapi.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notification.email")
public record NotificationEmailProperties(String frontendUrl) {}
