package pl.sgorski.nethelt.webapi.notification.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.sgorski.nethelt.webapi.notification.config.TelegramProperties;
import pl.sgorski.nethelt.webapi.notification.dto.webhook.TelegramUpdate;
import pl.sgorski.nethelt.webapi.notification.service.TelegramWebhookService;

@Slf4j
@RestController
@RequestMapping(value = "/telegram/webhook", version = "1")
@RequiredArgsConstructor
public class TelegramWebhookController {

  private static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

  private final TelegramProperties properties;
  private final TelegramWebhookService telegramWebhookService;

  @PostMapping
  public ResponseEntity<Void> receive(
      @RequestHeader(value = SECRET_HEADER, required = false) String secret,
      @RequestBody TelegramUpdate update) {
    if (!isSecretValid(secret)) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    try {
      telegramWebhookService.handle(update);
    } catch (Exception e) {
      log.warn("Failed to handle Telegram update: {}", e.getMessage(), e);
    }
    return ResponseEntity.ok().build();
  }

  private boolean isSecretValid(@Nullable String secret) {
    var expected = properties.webhookSecret();
    if (expected.isBlank() || secret == null) {
      return false;
    }
    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8));
  }
}
