package pl.sgorski.nethelt.webapi.features.error_log.service;

import static pl.sgorski.nethelt.webapi.features.error_log.repository.ErrorLogSpecifications.*;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.exception.domain.error_log.ErrorLogNotFoundException;
import pl.sgorski.nethelt.webapi.features.error_log.config.ErrorLogProperties;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;
import pl.sgorski.nethelt.webapi.features.error_log.dto.command.ErrorLogFilterCommand;
import pl.sgorski.nethelt.webapi.features.error_log.logging.ErrorLogBuffer;
import pl.sgorski.nethelt.webapi.features.error_log.repository.ErrorLogRepository;

@Service
@RequiredArgsConstructor
public class ErrorLogService {

  private final ErrorLogRepository errorLogRepository;
  private final ErrorLogBuffer errorLogBuffer;
  private final ErrorLogProperties properties;

  @Transactional
  public int saveBufferedErrorLogs() {
    var errorLogs = errorLogBuffer.drain();
    errorLogRepository.saveAll(errorLogs);
    return errorLogs.size();
  }

  @Transactional(readOnly = true)
  public Page<ErrorLog> getErrorLogs(ErrorLogFilterCommand filter, Pageable pageable) {
    Specification<ErrorLog> specification = Specification.unrestricted();
    if (filter.from() != null) {
      specification = specification.and(occurredFrom(filter.from()));
    }
    if (filter.to() != null) {
      specification = specification.and(occurredBefore(filter.to()));
    }
    if (filter.search() != null && !filter.search().isBlank()) {
      specification = specification.and(textContains(filter.search()));
    }
    return errorLogRepository.findAll(specification, pageable);
  }

  @Transactional(readOnly = true)
  public ErrorLog getErrorLog(Long errorLogId) {
    return errorLogRepository
        .findById(errorLogId)
        .orElseThrow(() -> new ErrorLogNotFoundException(errorLogId));
  }

  @Transactional
  public int deleteExpiredErrorLogs() {
    return errorLogRepository.deleteOccurredBefore(Instant.now().minus(properties.retention()));
  }
}
