package pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request;

import java.util.List;
import java.util.Map;

/** Norms are keyed by the window's {@code device_id}. */
public record PredictRequest(
    String sensitivity,
    List<PredictWindowRequest> windows,
    Map<String, PredictNormRequest> norms) {}
