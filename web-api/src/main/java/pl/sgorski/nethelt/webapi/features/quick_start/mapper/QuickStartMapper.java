package pl.sgorski.nethelt.webapi.features.quick_start.mapper;

import org.mapstruct.Mapper;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStart;
import pl.sgorski.nethelt.webapi.features.quick_start.dto.response.QuickStartResponse;

@Mapper(componentModel = "spring")
public interface QuickStartMapper {

  QuickStartResponse toResponse(QuickStart quickStart);
}
