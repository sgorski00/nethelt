package pl.sgorski.nethelt.webapi.config.cache;

import static pl.sgorski.nethelt.webapi.config.cache.CacheNames.SPECS;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.cache.autoconfigure.CacheManagerCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1) // to run after the commit
public class CacheConfig {

  @Bean
  CacheManagerCustomizer<CaffeineCacheManager> caffeineCachesCustomizer() {
    return cacheManager -> {
      cacheManager.setAllowNullValues(false);
      SPECS.forEach(
          spec ->
              cacheManager.registerCustomCache(
                  spec.name(),
                  Caffeine.newBuilder()
                      .expireAfterWrite(spec.ttl())
                      .maximumSize(spec.maxSize())
                      .recordStats()
                      .build()));
    };
  }
}
