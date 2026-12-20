package pl.sgorski.nethelt.webapi.features.error_log.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Attaches {@link DatabaseErrorLogAppender} to the root logger for the lifetime of the context. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ErrorLogAppenderRegistrar {

  private final ErrorLogBuffer buffer;

  private @Nullable DatabaseErrorLogAppender appender;

  @PostConstruct
  void attach() {
    if (!(LoggerFactory.getILoggerFactory() instanceof LoggerContext context)) {
      log.warn("Logback is not the logging backend, error logs will not be saved in the database");
      return;
    }
    var databaseAppender = new DatabaseErrorLogAppender(buffer);
    databaseAppender.setContext(context);
    databaseAppender.setName("DATABASE_ERROR_LOG");
    databaseAppender.start();
    context.getLogger(Logger.ROOT_LOGGER_NAME).addAppender(databaseAppender);
    appender = databaseAppender;
  }

  @PreDestroy
  void detach() {
    if (appender == null) {
      return;
    }
    var context = (LoggerContext) LoggerFactory.getILoggerFactory();
    context.getLogger(Logger.ROOT_LOGGER_NAME).detachAppender(appender);
    appender.stop();
    appender = null;
  }
}
