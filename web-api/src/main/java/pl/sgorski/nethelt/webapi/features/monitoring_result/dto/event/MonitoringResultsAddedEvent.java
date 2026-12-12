package pl.sgorski.nethelt.webapi.features.monitoring_result.dto.event;

import java.util.Set;

public record MonitoringResultsAddedEvent(Set<Long> taskIds) {}
