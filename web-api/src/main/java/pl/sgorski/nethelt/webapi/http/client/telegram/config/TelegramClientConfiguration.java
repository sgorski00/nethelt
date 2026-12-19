package pl.sgorski.nethelt.webapi.http.client.telegram.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;
import pl.sgorski.nethelt.webapi.http.client.telegram.TelegramClient;

@Configuration
@ImportHttpServices(
    group = "telegram",
    types = {TelegramClient.class})
public class TelegramClientConfiguration {}
