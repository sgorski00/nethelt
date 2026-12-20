package pl.sgorski.nethelt.webapi.features.error_log.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.AppenderBase;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;

@RequiredArgsConstructor
public class DatabaseErrorLogAppender extends AppenderBase<ILoggingEvent> {

  private final ErrorLogBuffer buffer;

  @Override
  protected void append(ILoggingEvent event) {
    if (!event.getLevel().isGreaterOrEqual(Level.ERROR)) {
      return;
    }
    var request = currentRequest();
    buffer.add(
        new ErrorLog(
            event.getInstant(),
            event.getLoggerName(),
            Objects.requireNonNullElse(event.getFormattedMessage(), ""),
            event.getThrowableProxy() == null
                ? null
                : ThrowableProxyUtil.asString(event.getThrowableProxy()),
            request == null ? null : request.getMethod(),
            request == null ? null : request.getRequestURI()));
  }

  private static @Nullable HttpServletRequest currentRequest() {
    try {
      return RequestContextHolder.getRequestAttributes()
              instanceof ServletRequestAttributes attributes
          ? attributes.getRequest()
          : null;
    } catch (IllegalStateException e) {
      return null;
    }
  }
}
