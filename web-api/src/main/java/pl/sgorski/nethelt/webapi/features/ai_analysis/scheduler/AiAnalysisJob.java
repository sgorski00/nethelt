package pl.sgorski.nethelt.webapi.features.ai_analysis.scheduler;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.ai_analysis.service.AiAnalysisService;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiAnalysisJob {

  private final AiAnalysisService aiAnalysisService;
  private final AtomicBoolean running = new AtomicBoolean(false);

  @Scheduled(cron = "${ai.analysis.cron}")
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
