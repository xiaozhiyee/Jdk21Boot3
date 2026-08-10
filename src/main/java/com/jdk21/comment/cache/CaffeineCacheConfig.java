package com.jdk21.comment.cache;


import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Configuration
public class CaffeineCacheConfig {


    /**
     * 配置Caffeine缓存管理器（支持动态过期）
     */
    @Bean
    public CacheManager caffeineCacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        // 基础Caffeine配置，实际使用时动态调整过期时间
        Caffeine<Object, Object> caffeine = Caffeine.newBuilder()
                .maximumSize(10000)
                .expireAfterWrite(300, TimeUnit.SECONDS);

        // 创建默认缓存
        CaffeineCache defaultCache = new CaffeineCache("defaultCache", caffeine.build());
        cacheManager.setCaches(Collections.singletonList(defaultCache));
        return cacheManager;
    }
}
