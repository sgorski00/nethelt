package pl.sgorski.nethelt.webapi.notification.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pl.sgorski.nethelt.webapi.notification.config.TelegramProperties;
import pl.sgorski.nethelt.webapi.notification.domain.TelegramLink;
import pl.sgorski.nethelt.webapi.notification.dto.response.TelegramLinkResponse;
import pl.sgorski.nethelt.webapi.notification.dto.response.TelegramLinkStartResponse;
import pl.sgorski.nethelt.webapi.notification.service.TelegramLinkService;
import pl.sgorski.nethelt.webapi.security.authenticated.AuthenticatedUserResolver;

@RestController
@RequestMapping(value = "/notifications/telegram", version = "1")
@RequiredArgsConstructor
public class TelegramLinkController {

  private final AuthenticatedUserResolver authenticatedUserResolver;
  private final TelegramLinkService telegramLinkService;
  private final TelegramProperties properties;

  @GetMapping
  public ResponseEntity<TelegramLinkResponse> getLink(Authentication authentication) {
    var userId = authenticatedUserResolver.requireUserId(authentication);
    var response =
        telegramLinkService
            .find(userId)
            .filter(TelegramLink::isLinked)
            .map(link -> new TelegramLinkResponse(true, link.getLinkedAt()))
            .orElseGet(() -> new TelegramLinkResponse(false, null));
    return ResponseEntity.ok(response);
  }

  @PostMapping("/link")
  public ResponseEntity<TelegramLinkStartResponse> startLinking(Authentication authentication) {
    var userId = authenticatedUserResolver.requireUserId(authentication);
    var token = telegramLinkService.startLinking(userId);
    var response =
        new TelegramLinkStartResponse(
            telegramLinkService.buildDeepLink(token), properties.linkTokenExpiration());
    return ResponseEntity.ok(response);
  }

  @DeleteMapping
  public ResponseEntity<Void> unlink(Authentication authentication) {
    var userId = authenticatedUserResolver.requireUserId(authentication);
    telegramLinkService.unlink(userId);
    return ResponseEntity.noContent().build();
  }
}
