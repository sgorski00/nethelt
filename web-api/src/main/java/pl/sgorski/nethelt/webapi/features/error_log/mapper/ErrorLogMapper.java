package pl.sgorski.nethelt.webapi.features.error_log.mapper;

import org.mapstruct.Mapper;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;
import pl.sgorski.nethelt.webapi.features.error_log.dto.response.ErrorLogResponse;
import pl.sgorski.nethelt.webapi.features.error_log.dto.response.ErrorLogSummaryResponse;

@Mapper(componentModel = "spring")
public interface ErrorLogMapper {
  ErrorLogSummaryResponse toSummaryResponse(ErrorLog errorLog);

  ErrorLogResponse toResponse(ErrorLog errorLog);
}
