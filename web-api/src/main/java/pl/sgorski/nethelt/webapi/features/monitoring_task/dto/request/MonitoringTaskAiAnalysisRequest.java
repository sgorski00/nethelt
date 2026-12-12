package pl.sgorski.nethelt.webapi.features.monitoring_task.dto.request;

import jakarta.validation.constraints.NotNull;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;

public record MonitoringTaskAiAnalysisRequest(
    @NotNull(message = "AI sensitivity must be selected") AiSensitivity sensitivity,
    @NotNull(message = "Anomaly notifications must be turned on or off") Boolean notifyOnAnomaly) {}
