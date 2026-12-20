package pl.sgorski.nethelt.webapi.features.error_log.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Getter
@Entity
@Table(name = "error_logs")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErrorLog {

  public static final int MAX_LOGGER_LENGTH = 255;
  public static final int MAX_REQUEST_METHOD_LENGTH = 16;
  public static final int MAX_REQUEST_PATH_LENGTH = 2048;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Instant occurredAt;

  @Column(nullable = false, length = MAX_LOGGER_LENGTH)
  private String logger;

  @Column(nullable = false, columnDefinition = "text")
  private String message;

  @Nullable
  @Column(columnDefinition = "text")
  private String stackTrace;

  @Nullable
  @Column(length = MAX_REQUEST_METHOD_LENGTH)
  private String requestMethod;

  @Nullable
  @Column(length = MAX_REQUEST_PATH_LENGTH)
  private String requestPath;

  public ErrorLog(
      Instant occurredAt,
      String logger,
      String message,
      @Nullable String stackTrace,
      @Nullable String requestMethod,
      @Nullable String requestPath) {
    this.occurredAt = occurredAt;
    this.logger = truncate(logger, MAX_LOGGER_LENGTH);
    this.message = message;
    this.stackTrace = stackTrace;
    this.requestMethod =
        requestMethod == null ? null : truncate(requestMethod, MAX_REQUEST_METHOD_LENGTH);
    this.requestPath = requestPath == null ? null : truncate(requestPath, MAX_REQUEST_PATH_LENGTH);
  }

  private static String truncate(String value, int maxLength) {
    return value.length() > maxLength ? value.substring(0, maxLength) : value;
  }
}
