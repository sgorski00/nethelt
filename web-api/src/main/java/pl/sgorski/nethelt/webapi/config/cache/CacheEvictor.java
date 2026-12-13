package pl.sgorski.nethelt.webapi.config.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class CacheEvictor {

  private final CacheManager cacheManager;

  public void evictAfterCommit(String cacheName, Object key) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      evict(cacheName, key);
      return;
    }
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCommit() {
            evict(cacheName, key);
          }
        });
  }

  private void evict(String cacheName, Object key) {
    var cache = cacheManager.getCache(cacheName);
    if (cache != null) {
      cache.evict(key);
    }
  }
}
