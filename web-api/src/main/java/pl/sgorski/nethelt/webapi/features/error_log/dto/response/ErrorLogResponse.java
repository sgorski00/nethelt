package pl.sgorski.nethelt.webapi.features.error_log.dto.response;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record ErrorLogResponse(
    Long id,
    Instant occurredAt,
    String logger,
    String message,
    @Nullable String stackTrace,
    @Nullable String requestMethod,
    @Nullable String requestPath) {}
