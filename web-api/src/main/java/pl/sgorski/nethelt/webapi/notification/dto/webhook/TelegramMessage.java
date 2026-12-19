package pl.sgorski.nethelt.webapi.notification.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.jspecify.annotations.Nullable;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramMessage(@Nullable TelegramChat chat, @Nullable String text) {}
