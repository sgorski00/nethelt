package pl.sgorski.nethelt.webapi.features.error_log.repository;

import java.time.Instant;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ErrorLogSpecifications {

  public static Specification<ErrorLog> occurredFrom(Instant from) {
    return (root, _, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), from);
  }

  public static Specification<ErrorLog> occurredBefore(Instant to) {
    return (root, _, cb) -> cb.lessThan(root.get("occurredAt"), to);
  }

  public static Specification<ErrorLog> textContains(String text) {
    var pattern = "%" + escapeLike(text.strip().toLowerCase(Locale.ROOT)) + "%";
    return (root, _, cb) ->
        cb.or(
            cb.like(cb.lower(root.get("message")), pattern, '\\'),
            cb.like(cb.lower(root.get("logger")), pattern, '\\'),
            cb.like(cb.lower(root.get("requestPath")), pattern, '\\'),
            cb.like(cb.lower(root.get("stackTrace")), pattern, '\\'));
  }

  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
