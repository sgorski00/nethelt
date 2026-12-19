package pl.sgorski.nethelt.webapi.http.client.telegram.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SendMessageRequest(@JsonProperty("chat_id") long chatId, String text) {}
