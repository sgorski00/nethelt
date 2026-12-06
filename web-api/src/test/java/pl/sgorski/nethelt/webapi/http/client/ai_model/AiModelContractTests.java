package pl.sgorski.nethelt.webapi.http.client.ai_model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictNormRequest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictRequest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictWindowRequest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.response.PredictResponse;
import tools.jackson.databind.json.JsonMapper;

/** Field names and formats expected by ai-model/src/ai_model/api.py. */
public class AiModelContractTests {

  private final JsonMapper jsonMapper = JsonMapper.builder().build();

  @Test
  void request_shouldUseFieldNamesOfTheModel() {
    var request =
        new PredictRequest(
            "MEDIUM",
            List.of(
                new PredictWindowRequest(
                    "7",
                    "NETWORK_DEVICE",
                    Instant.parse("2026-11-14T10:05:00Z"),
                    10,
                    9,
                    null,
                    0.1)),
            Map.of("7", new PredictNormRequest(4.0, 0.5, 0.005, 2000)));

    var json = jsonMapper.readTree(jsonMapper.writeValueAsString(request));

    var window = json.get("windows").get(0);
    assertEquals("2026-11-14T10:05:00Z", window.get("window_start").asString());
    assertEquals(10, window.get("n_pings").asInt());
    assertEquals(9, window.get("n_successful").asInt());
    assertTrue(window.get("ping_avg_1m").isNull());
    assertEquals(0.1, window.get("packet_loss_1m").asDouble());
    assertEquals("NETWORK_DEVICE", window.get("device_type").asString());
    var norm = json.get("norms").get("7");
    assertEquals(0.005, norm.get("loss_rate").asDouble());
    assertEquals(2000, norm.get("history_minutes").asInt());
  }

  @Test
  void response_shouldBeReadFromTheModelAnswer() {
    var answer =
        """
        {"model_version": "20261206-121116", "results": [
          {"device_id": "7", "window_start": "2026-11-14T10:05:00+00:00", "score": null,
           "anomaly": true, "baseline_status": "NO_BASELINE", "model_version": "20261206-121116"}]}
        """;

    var response = jsonMapper.readValue(answer, PredictResponse.class);

    var result = response.results().getFirst();
    assertEquals("20261206-121116", response.modelVersion());
    assertEquals(Instant.parse("2026-11-14T10:05:00Z"), result.windowStart().toInstant());
    assertNull(result.score());
    assertTrue(result.anomaly());
    assertEquals("NO_BASELINE", result.baselineStatus());
  }
}
