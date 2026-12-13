package pl.sgorski.nethelt.webapi.features.quick_start.dto.response;

import java.util.Set;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStartStep;

public record QuickStartResponse(boolean hidden, Set<QuickStartStep> completedSteps) {}
