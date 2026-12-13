package pl.sgorski.nethelt.webapi.benchmark;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import pl.sgorski.nethelt.webapi.config.cache.CacheNames;
import pl.sgorski.nethelt.webapi.features.monitoring_task.dto.response.MonitoringTaskClientResponse;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationChannel;
import pl.sgorski.nethelt.webapi.security.agent.AgentPrincipal;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

class RedisCacheBenchmarkConfig {

  @Bean
  RedisCacheManagerBuilderCustomizer redisCachesCustomizer(
      RedisConnectionFactory connectionFactory, JsonMapper jsonMapper) {
    var types = jsonMapper.getTypeFactory();
    Map<String, JavaType> valueTypes =
        Map.of(
            CacheNames.AGENT_PRINCIPALS,
            types.constructType(AgentPrincipal.class),
            CacheNames.AGENT_MONITORING_TASKS,
            types.constructCollectionType(List.class, MonitoringTaskClientResponse.class),
            CacheNames.NOTIFICATION_CHANNELS,
            types.constructCollectionType(Set.class, NotificationChannel.class));
    return builder -> {
      // writes are asynchronous by default, so a read right after an eviction could see old data
      builder.cacheWriter(
          RedisCacheWriter.create(
              connectionFactory, RedisCacheWriter.RedisCacheWriterConfigurer::immediateWrites));
      CacheNames.SPECS.forEach(
          spec ->
              builder.withCacheConfiguration(
                  spec.name(),
                  RedisCacheConfiguration.defaultCacheConfig()
                      .entryTtl(spec.ttl())
                      .disableCachingNullValues()
                      .serializeValuesWith(
                          SerializationPair.fromSerializer(
                              new JacksonJsonRedisSerializer<>(
                                  jsonMapper, valueTypes.get(spec.name()))))));
    };
  }
}
