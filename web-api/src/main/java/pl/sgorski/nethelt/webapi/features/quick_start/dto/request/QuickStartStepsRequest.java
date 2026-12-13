package pl.sgorski.nethelt.webapi.features.quick_start.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.Set;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStartStep;

public record QuickStartStepsRequest(@NotEmpty Set<QuickStartStep> steps) {}
