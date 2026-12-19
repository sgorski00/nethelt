package pl.sgorski.nethelt.webapi.notification.dto.response;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record TelegramLinkResponse(boolean linked, @Nullable Instant linkedAt) {}
