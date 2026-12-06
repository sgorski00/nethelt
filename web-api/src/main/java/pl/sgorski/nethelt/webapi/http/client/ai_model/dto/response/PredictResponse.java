package pl.sgorski.nethelt.webapi.http.client.ai_model.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record PredictResponse(
    @JsonProperty("model_version") String modelVersion, List<PredictResultResponse> results) {}
