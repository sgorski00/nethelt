package pl.sgorski.nethelt.webapi.features.ai_analysis.scheduler;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.ai_analysis.service.AiAnalysisService;

/**
 * Fixed rate, not fixed delay: with virtual threads all fixed-delay jobs share one scheduler
 * thread, and a slow AI API would hold up the other jobs. A run is skipped while the previous one
 * is still going, so a window is never analysed twice.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiAnalysisJob {

  private final AiAnalysisService aiAnalysisService;
  private final AtomicBoolean running = new AtomicBoolean(false);

  @Scheduled(fixedRateString = "${ai.analysis.interval}")
  public void analyse() {
    if (!running.compareAndSet(false, true)) {
      log.warn("Previous AI analysis still running, skipping this one");
      return;
    }
    try {
      aiAnalysisService.analyse(Instant.now());
    } catch (Exception e) {
      log.error("Error during AI analysis", e);
    } finally {
      running.set(false);
    }
  }
}
