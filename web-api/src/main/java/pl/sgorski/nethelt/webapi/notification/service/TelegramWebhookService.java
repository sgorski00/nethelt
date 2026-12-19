package pl.sgorski.nethelt.webapi.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pl.sgorski.nethelt.webapi.exception.notification.TelegramLinkInvalidException;
import pl.sgorski.nethelt.webapi.http.client.telegram.TelegramClient;
import pl.sgorski.nethelt.webapi.http.client.telegram.dto.request.SendMessageRequest;
import pl.sgorski.nethelt.webapi.notification.dto.webhook.TelegramUpdate;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramWebhookService {

  private static final String START_COMMAND = "/start";
  private static final String STOP_COMMAND = "/stop";

  private final TelegramLinkService telegramLinkService;
  private final TelegramClient telegramClient;

  public void handle(TelegramUpdate update) {
    var message = update.message();
    if (message == null || message.chat() == null || message.text() == null) {
      return;
    }
    var chatId = message.chat().id();
    var text = message.text().trim();
    if (text.equals(STOP_COMMAND)) {
      handleStop(chatId);
    } else if (text.startsWith(START_COMMAND)) {
      handleStart(chatId, text.substring(START_COMMAND.length()).trim());
    }
  }

  private void handleStart(long chatId, String token) {
    if (token.isEmpty()) {
      reply(chatId, "Open the link from Nethelt notification settings to connect your account.");
      return;
    }
    try {
      telegramLinkService.completeLinking(token, chatId);
      reply(chatId, "Your Nethelt account is connected. Send /stop to disconnect it.");
    } catch (TelegramLinkInvalidException e) {
      reply(chatId, "This link is invalid or expired. Generate a new one in Nethelt settings.");
    }
  }

  private void handleStop(long chatId) {
    var unlinked = telegramLinkService.unlinkByChatId(chatId);
    reply(
        chatId,
        unlinked ? "Your Nethelt account is disconnected." : "No Nethelt account is connected.");
  }

  private void reply(long chatId, String text) {
    try {
      telegramClient.sendMessage(new SendMessageRequest(chatId, text));
    } catch (Exception e) {
      log.warn("Failed to reply to Telegram chat {}: {}", chatId, e.getMessage());
    }
  }
}
