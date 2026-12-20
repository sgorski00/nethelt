package pl.sgorski.nethelt.webapi.features.user.dto.command;

import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.user.domain.AccountStatus;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;

public record UserFilterCommand(
    @Nullable String search, @Nullable Role role, @Nullable AccountStatus status) {}
