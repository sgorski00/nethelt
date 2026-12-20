package pl.sgorski.nethelt.webapi.features.user_activity.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.sgorski.nethelt.webapi.features.user_activity.dto.param.UserStatisticsRange;
import pl.sgorski.nethelt.webapi.features.user_activity.dto.response.UserStatisticsResponse;
import pl.sgorski.nethelt.webapi.features.user_activity.mapper.UserStatisticsMapper;
import pl.sgorski.nethelt.webapi.features.user_activity.service.UserStatisticsService;

@RestController
@RequestMapping(value = "/admin/user-statistics", version = "1")
@RequiredArgsConstructor
public class AdminUserStatisticsController {

  private final UserStatisticsService userStatisticsService;
  private final UserStatisticsMapper userStatisticsMapper;

  @GetMapping
  public ResponseEntity<UserStatisticsResponse> getStatistics(
      @Valid @ModelAttribute UserStatisticsRange range) {
    var statistics = userStatisticsService.getStatistics(range.from(), range.to());
    return ResponseEntity.ok(userStatisticsMapper.toResponse(statistics));
  }
}
