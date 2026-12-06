package pl.sgorski.nethelt.webapi.http.client.github.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GithubEmailResponse(
    String email, @JsonProperty(value = "primary") boolean isPrimary) {}
