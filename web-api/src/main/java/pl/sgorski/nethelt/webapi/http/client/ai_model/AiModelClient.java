package pl.sgorski.nethelt.webapi.http.client.ai_model;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictRequest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.response.PredictResponse;

/** HTTP API of the anomaly detection model (ai-model module, AWS Lambda or local container). */
public interface AiModelClient {
  @PostExchange("/predict")
  PredictResponse predict(@RequestBody PredictRequest request);
}
