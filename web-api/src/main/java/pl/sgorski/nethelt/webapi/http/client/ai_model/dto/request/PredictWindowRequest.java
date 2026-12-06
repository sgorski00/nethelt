package pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record PredictWindowRequest(
    @JsonProperty("device_id") String deviceId,
    @JsonProperty("device_type") String deviceType,
    @JsonProperty("window_start") Instant windowStart,
    @JsonProperty("n_pings") long nPings,
    @JsonProperty("n_successful") long nSuccessful,
    @JsonProperty("ping_avg_1m") @Nullable Double pingAvgMs,
    @JsonProperty("packet_loss_1m") double packetLoss) {}
