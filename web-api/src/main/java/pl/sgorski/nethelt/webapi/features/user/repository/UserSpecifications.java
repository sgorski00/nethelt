package pl.sgorski.nethelt.webapi.features.user.repository;

import jakarta.persistence.criteria.JoinType;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import pl.sgorski.nethelt.webapi.features.user.domain.AccountStatus;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.domain.User;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UserSpecifications {

  public static Specification<User> emailOrUsernameContains(String text) {
    var pattern = "%" + escapeLike(text.strip().toLowerCase(Locale.ROOT)) + "%";
    return (root, _, cb) -> {
      var profile = root.join("profile", JoinType.LEFT);
      return cb.or(
          cb.like(cb.lower(root.get("email")), pattern, '\\'),
          cb.like(cb.lower(profile.get("username")), pattern, '\\'));
    };
  }

  public static Specification<User> hasRole(Role role) {
    return (root, _, cb) -> cb.equal(root.get("role"), role);
  }

  public static Specification<User> hasStatus(AccountStatus status) {
    return (root, _, cb) ->
        switch (status) {
          case ACTIVE -> cb.isNull(root.get("deletedAt"));
          case DELETED -> cb.isNotNull(root.get("deletedAt"));
        };
  }

  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
