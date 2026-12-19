package pl.sgorski.nethelt.webapi.notification.dto.response;

import java.time.Duration;

public record TelegramLinkStartResponse(String deepLink, Duration expiresIn) {}
