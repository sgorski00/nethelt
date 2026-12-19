package pl.sgorski.nethelt.webapi.notification.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.exception.notification.TelegramLinkInvalidException;
import pl.sgorski.nethelt.webapi.http.client.telegram.TelegramClient;
import pl.sgorski.nethelt.webapi.notification.dto.webhook.TelegramChat;
import pl.sgorski.nethelt.webapi.notification.dto.webhook.TelegramMessage;
import pl.sgorski.nethelt.webapi.notification.dto.webhook.TelegramUpdate;

@ExtendWith(MockitoExtension.class)
public class TelegramWebhookServiceTests {

  @Mock private TelegramLinkService telegramLinkService;
  @Mock private TelegramClient telegramClient;
  @InjectMocks private TelegramWebhookService service;

  @Test
  void handle_shouldLinkChat_onStartWithToken() {
    service.handle(update("/start abc"));

    verify(telegramLinkService).completeLinking("abc", 555L);
    verify(telegramClient).sendMessage(any());
  }

  @Test
  void handle_shouldReplyWithError_whenTokenInvalid() {
    doThrow(new TelegramLinkInvalidException())
        .when(telegramLinkService)
        .completeLinking("abc", 555L);

    service.handle(update("/start abc"));

    verify(telegramClient).sendMessage(any());
  }

  @Test
  void handle_shouldNotLink_onStartWithoutToken() {
    service.handle(update("/start"));

    verify(telegramLinkService, never()).completeLinking(any(), anyLong());
    verify(telegramClient).sendMessage(any());
  }

  @Test
  void handle_shouldUnlinkChat_onStop() {
    when(telegramLinkService.unlinkByChatId(555L)).thenReturn(true);

    service.handle(update("/stop"));

    verify(telegramLinkService).unlinkByChatId(555L);
    verify(telegramClient).sendMessage(any());
  }

  @Test
  void handle_shouldIgnoreOtherMessages() {
    service.handle(update("hello"));
    service.handle(new TelegramUpdate(null));

    verifyNoInteractions(telegramLinkService, telegramClient);
  }

  private TelegramUpdate update(String text) {
    return new TelegramUpdate(new TelegramMessage(new TelegramChat(555L, "private"), text));
  }
}
