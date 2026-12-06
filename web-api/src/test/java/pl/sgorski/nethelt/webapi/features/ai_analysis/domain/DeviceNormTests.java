package pl.sgorski.nethelt.webapi.features.ai_analysis.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

public class DeviceNormTests {

  private static final Instant START = Instant.parse("2026-10-10T10:00:00Z");

  @Test
  void from_shouldMatchDeviceNormOfTheAiModel() {
    // the same windows give {'median': 4.75, 'spread': 0.7413, 'loss_rate': 0.025,
    // 'history_minutes': 4} in ai_model.features.device_norm
    var history =
        List.of(
            window(0, 10, 4.0),
            window(1, 9, 5.0),
            window(2, 10, 7.0),
            window(3, 0, null),
            window(4, 10, 4.5));

    var norm = DeviceNorm.from(history).orElseThrow();

    assertEquals(4.75, norm.median(), 1e-9);
    assertEquals(0.7413, norm.spread(), 1e-9);
    assertEquals(0.025, norm.lossRate(), 1e-9);
    assertEquals(4, norm.historyMinutes());
  }

  @Test
  void from_shouldKeepMinimalSpreadAndLoss_whenDeviceIsPerfectlyStable() {
    var norm = DeviceNorm.from(List.of(window(0, 10, 2.0), window(1, 10, 2.0))).orElseThrow();

    assertEquals(0.1, norm.spread(), 1e-9);
    assertEquals(0.005, norm.lossRate(), 1e-9);
  }

  @Test
  void from_shouldBeEmpty_whenOnlyOutagesAreKnown() {
    assertTrue(DeviceNorm.from(List.of(window(0, 1, 9.0), window(1, 0, null))).isEmpty());
  }

  @Test
  void isOutage_shouldDependOnShareOfLostPings() {
    assertTrue(window(0, 2, 5.0).isOutage());
    assertFalse(window(0, 3, 5.0).isOutage());
    assertFalse(new PingWindow(START, 1, 1, 5.0).isOutage());
  }

  private static PingWindow window(int minute, long nSuccessful, @Nullable Double avg) {
    return new PingWindow(START.plusSeconds(60L * minute), 10, nSuccessful, avg);
  }
}
