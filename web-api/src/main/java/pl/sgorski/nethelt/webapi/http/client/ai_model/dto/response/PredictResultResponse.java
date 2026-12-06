package pl.sgorski.nethelt.webapi.http.client.ai_model.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import org.jspecify.annotations.Nullable;

/** {@code score} is empty for a device without a norm that answered. */
public record PredictResultResponse(
    @JsonProperty("device_id") String deviceId,
    @JsonProperty("window_start") OffsetDateTime windowStart,
    @Nullable Double score,
    boolean anomaly,
    @JsonProperty("baseline_status") String baselineStatus,
    @JsonProperty("model_version") String modelVersion) {}
