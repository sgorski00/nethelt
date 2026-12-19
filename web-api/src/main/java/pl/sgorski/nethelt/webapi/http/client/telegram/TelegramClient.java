package pl.sgorski.nethelt.webapi.http.client.telegram;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;
import pl.sgorski.nethelt.webapi.http.client.telegram.dto.request.SendMessageRequest;

public interface TelegramClient {
  @PostExchange("/sendMessage")
  void sendMessage(@RequestBody SendMessageRequest request);
}
