package pl.sgorski.nethelt.webapi.features.error_log.dto.command;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record ErrorLogFilterCommand(
    @Nullable Instant from, @Nullable Instant to, @Nullable String search) {}
