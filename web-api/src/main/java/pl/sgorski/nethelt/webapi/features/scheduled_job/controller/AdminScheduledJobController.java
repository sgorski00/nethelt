package pl.sgorski.nethelt.webapi.features.scheduled_job.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.sgorski.nethelt.webapi.features.scheduled_job.dto.response.ScheduledJobResponse;
import pl.sgorski.nethelt.webapi.features.scheduled_job.mapper.ScheduledJobMapper;
import pl.sgorski.nethelt.webapi.features.scheduled_job.service.ScheduledJobService;

@RestController
@RequestMapping(value = "/admin/scheduled-jobs", version = "1")
@RequiredArgsConstructor
public class AdminScheduledJobController {

  private final ScheduledJobService scheduledJobService;
  private final ScheduledJobMapper scheduledJobMapper;

  @GetMapping
  public ResponseEntity<List<ScheduledJobResponse>> getJobs() {
    return ResponseEntity.ok(
        scheduledJobService.getJobs().stream().map(scheduledJobMapper::toResponse).toList());
  }

  @PostMapping("/{jobId}/run")
  public ResponseEntity<Void> runJob(@PathVariable("jobId") String jobId) {
    scheduledJobService.runManually(jobId);
    return ResponseEntity.accepted().build();
  }
}
