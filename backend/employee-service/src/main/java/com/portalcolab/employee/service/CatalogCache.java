package com.portalcolab.employee.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.portalcolab.employee.dto.CatalogItem;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class CatalogCache {
    private static final Logger log=LoggerFactory.getLogger(CatalogCache.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final boolean enabled;
    private final Duration ttl;
    public CatalogCache(StringRedisTemplate redis,ObjectMapper json,
        @Value("${portal.catalog-cache.enabled:true}") boolean enabled,
        @Value("${portal.catalog-cache.ttl-seconds:60}") long seconds) {
        this.redis=redis; this.json=json; this.enabled=enabled;
        this.ttl=Duration.ofSeconds(Math.max(1,seconds));
    }
    private String key(String catalog) { return "portal:employee:catalog:v1:"+catalog; }

    public List<CatalogItem> get(String catalog,Supplier<List<CatalogItem>> source) {
        if(!enabled) return source.get();
        try {
            String cached=redis.opsForValue().get(key(catalog));
            if(cached!=null) return json.readValue(cached,new TypeReference<List<CatalogItem>>(){});
        } catch(Exception ex) {
            log.warn("Catalog cache read unavailable");
        }
        var items=source.get();
        try {
            redis.opsForValue().set(key(catalog),json.writeValueAsString(items),ttl);
        } catch(Exception ex) {
            log.warn("Catalog cache write unavailable");
        }
        return items;
    }

    public void invalidateAfterCommit(String catalog) {
        if(!enabled) return;
        if(TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { invalidate(catalog); }
            });
        } else invalidate(catalog);
    }
    private void invalidate(String catalog) {
        try { redis.delete(key(catalog)); }
        catch(Exception ex) { log.warn("Catalog cache invalidation unavailable; TTL bounds stale reads"); }
    }
}
