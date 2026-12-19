package pl.sgorski.nethelt.webapi.notification.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.jspecify.annotations.Nullable;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramChat(long id, @Nullable String type) {}
