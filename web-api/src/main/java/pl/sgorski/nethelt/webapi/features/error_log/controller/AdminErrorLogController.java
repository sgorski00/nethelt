package pl.sgorski.nethelt.webapi.features.error_log.controller;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.sgorski.nethelt.webapi.features.error_log.dto.command.ErrorLogFilterCommand;
import pl.sgorski.nethelt.webapi.features.error_log.dto.response.ErrorLogResponse;
import pl.sgorski.nethelt.webapi.features.error_log.dto.response.ErrorLogSummaryResponse;
import pl.sgorski.nethelt.webapi.features.error_log.mapper.ErrorLogMapper;
import pl.sgorski.nethelt.webapi.features.error_log.service.ErrorLogService;

@RestController
@RequestMapping(value = "/admin/error-logs", version = "1")
@RequiredArgsConstructor
public class AdminErrorLogController {

  private final ErrorLogService errorLogService;
  private final ErrorLogMapper errorLogMapper;

  @GetMapping
  public ResponseEntity<Page<ErrorLogSummaryResponse>> getErrorLogs(
      @RequestParam(name = "from", required = false) Instant from,
      @RequestParam(name = "to", required = false) Instant to,
      @RequestParam(name = "search", required = false) String search,
      @PageableDefault(sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {
    var filter = new ErrorLogFilterCommand(from, to, search);
    var errorLogs =
        errorLogService.getErrorLogs(filter, pageable).map(errorLogMapper::toSummaryResponse);
    return ResponseEntity.ok(errorLogs);
  }

  @GetMapping("/{errorLogId}")
  public ResponseEntity<ErrorLogResponse> getErrorLog(@PathVariable("errorLogId") Long errorLogId) {
    return ResponseEntity.ok(errorLogMapper.toResponse(errorLogService.getErrorLog(errorLogId)));
  }
}
