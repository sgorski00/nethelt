package pl.sgorski.nethelt.webapi.features.ai_analysis.dto.event;

import java.util.Set;

/** Tasks that got at least one new AI analysis result. */
public record AiAnalysisResultsAddedEvent(Set<Long> taskIds) {}
