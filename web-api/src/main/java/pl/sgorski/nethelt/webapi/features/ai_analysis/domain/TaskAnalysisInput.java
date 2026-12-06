package pl.sgorski.nethelt.webapi.features.ai_analysis.domain;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.AiSensitivity;

public record TaskAnalysisInput(
    Long taskId,
    DeviceType deviceType,
    AiSensitivity sensitivity,
    List<PingWindow> windows,
    Instant firstNewWindow,
    @Nullable DeviceNorm norm) {

  public String deviceId() {
    return taskId.toString();
  }
}
