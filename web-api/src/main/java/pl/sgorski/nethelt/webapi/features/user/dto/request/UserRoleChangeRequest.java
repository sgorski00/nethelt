package pl.sgorski.nethelt.webapi.features.user.dto.request;

import jakarta.validation.constraints.NotNull;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;

public record UserRoleChangeRequest(@NotNull Role role) {}
