package pl.sgorski.nethelt.webapi.exception.domain.error_log;

import pl.sgorski.nethelt.webapi.exception.application.NotFoundException;

public final class ErrorLogNotFoundException extends NotFoundException {
  public ErrorLogNotFoundException(Long errorLogId) {
    super("Error log with ID " + errorLogId + " not found");
  }
}
