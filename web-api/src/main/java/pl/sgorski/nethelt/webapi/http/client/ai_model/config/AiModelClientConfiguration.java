package pl.sgorski.nethelt.webapi.http.client.ai_model.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;
import pl.sgorski.nethelt.webapi.http.client.ai_model.AiModelClient;

@Configuration
@ImportHttpServices(
    group = "ai-model",
    types = {AiModelClient.class})
public class AiModelClientConfiguration {}
