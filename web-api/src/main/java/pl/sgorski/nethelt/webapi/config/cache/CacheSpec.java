package pl.sgorski.nethelt.webapi.config.cache;

import java.time.Duration;

public record CacheSpec(String name, Duration ttl, long maxSize) {}
