package pl.sgorski.nethelt.webapi.features.quick_start.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pl.sgorski.nethelt.webapi.features.quick_start.dto.request.QuickStartHiddenRequest;
import pl.sgorski.nethelt.webapi.features.quick_start.dto.request.QuickStartStepsRequest;
import pl.sgorski.nethelt.webapi.features.quick_start.dto.response.QuickStartResponse;
import pl.sgorski.nethelt.webapi.features.quick_start.mapper.QuickStartMapper;
import pl.sgorski.nethelt.webapi.features.quick_start.service.QuickStartService;
import pl.sgorski.nethelt.webapi.security.authenticated.AuthenticatedUserResolver;

@RestController
@RequestMapping(value = "/quick-start", version = "1")
@RequiredArgsConstructor
public class QuickStartController {

  private final AuthenticatedUserResolver authenticatedUserResolver;
  private final QuickStartService quickStartService;
  private final QuickStartMapper quickStartMapper;

  @GetMapping
  public ResponseEntity<QuickStartResponse> getQuickStart(Authentication authentication) {
    var userId = authenticatedUserResolver.requireUserId(authentication);
    return ResponseEntity.ok(quickStartMapper.toResponse(quickStartService.getQuickStart(userId)));
  }

  @PutMapping("/hidden")
  public ResponseEntity<QuickStartResponse> setHidden(
      Authentication authentication, @RequestBody QuickStartHiddenRequest request) {
    var userId = authenticatedUserResolver.requireUserId(authentication);
    var quickStart = quickStartService.setHidden(userId, request.hidden());
    return ResponseEntity.ok(quickStartMapper.toResponse(quickStart));
  }

  @PutMapping("/completed-steps")
  public ResponseEntity<QuickStartResponse> completeSteps(
      Authentication authentication, @Valid @RequestBody QuickStartStepsRequest request) {
    var userId = authenticatedUserResolver.requireUserId(authentication);
    var quickStart = quickStartService.completeSteps(userId, request.steps());
    return ResponseEntity.ok(quickStartMapper.toResponse(quickStart));
  }
}
