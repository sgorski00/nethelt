package pl.sgorski.nethelt.webapi.features.monitoring_task.dto.command;

import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;

public record MonitoringTaskAiAnalysisCommand(AiSensitivity sensitivity, boolean notifyOnAnomaly) {}
