package pl.sgorski.nethelt.webapi.features.user.dto.response;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.user.domain.AccountStatus;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;

public record AdminUserResponse(
    Long id,
    String email,
    @Nullable String username,
    Role role,
    List<String> providers,
    boolean isLocal,
    AccountStatus status,
    Instant createdAt,
    @Nullable Instant deletedAt) {}
