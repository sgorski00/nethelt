package pl.sgorski.nethelt.webapi.features.ai_analysis.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import pl.sgorski.nethelt.webapi.exception.domain.ai_analysis.AiAnalysisResultValidationFailedException;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

public class AiAnalysisResultTests {

  @ParameterizedTest
  @NullSource
  @ValueSource(doubles = {0.0, 0.42, 1.0})
  void constructor_shouldAcceptScore_whenEmptyOrBetweenZeroAndOne(@Nullable Double score) {
    assertDoesNotThrow(() -> result(score));
  }

  @ParameterizedTest
  @ValueSource(doubles = {-0.01, 1.01, Double.NaN})
  void constructor_shouldRejectScore_whenOutsideZeroToOne(double score) {
    assertThrows(AiAnalysisResultValidationFailedException.class, () -> result(score));
  }

  private static AiAnalysisResult result(@Nullable Double score) {
    return new AiAnalysisResult(
        TestMonitoringTaskFactory.createTask(),
        Instant.parse("2026-10-10T10:00:00Z"),
        score,
        false,
        BaselineStatus.READY,
        "test-model");
  }
}
