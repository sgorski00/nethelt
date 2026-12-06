package pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PredictNormRequest(
    double median,
    double spread,
    @JsonProperty("loss_rate") double lossRate,
    @JsonProperty("history_minutes") long historyMinutes) {}
