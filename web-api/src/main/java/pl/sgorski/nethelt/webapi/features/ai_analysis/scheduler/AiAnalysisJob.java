package pl.sgorski.nethelt.webapi.features.ai_analysis.scheduler;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.ai_analysis.service.AiAnalysisService;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiAnalysisJob implements ScheduledJob {

  private final AiAnalysisService aiAnalysisService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.cron("${ai.analysis.cron}");
  }

  @Override
  public void run() {
    try {
      aiAnalysisService.analyse(Instant.now());
    } catch (Exception e) {
      log.error("Error during AI analysis", e);
    }
  }
}
