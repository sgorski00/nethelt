package pl.sgorski.nethelt.webapi.features.agent.scheduler;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.agent.service.AgentAvailabilityService;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.JobSchedule;
import pl.sgorski.nethelt.webapi.features.scheduled_job.domain.ScheduledJob;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentAvailabilityCheckJob implements ScheduledJob {

  private final AgentAvailabilityService agentAvailabilityService;

  @Override
  public JobSchedule schedule() {
    return JobSchedule.fixedDelay("${agent.availability.check-interval}");
  }

  @Override
  public void run() {
    try {
      var now = Instant.now();
      var agentIds = agentAvailabilityService.findAgentIdsToMarkOffline(now);
      log.debug("Marking {} agents as offline", agentIds.size());
      agentIds.forEach(agentId -> markOffline(agentId, now));
    } catch (Exception e) {
      log.error("Error during agent availability check", e);
    }
  }

  private void markOffline(Long agentId, Instant now) {
    try {
      agentAvailabilityService.markOffline(agentId, now);
    } catch (Exception e) {
      log.error("Failed to mark agent with ID {} as offline", agentId, e);
    }
  }
}
