package pl.sgorski.nethelt.webapi.features.monitoring_task.dto.event;

public record AiAnalysisEnabledEvent(Long taskId, boolean notifyOnAnomaly) {}
