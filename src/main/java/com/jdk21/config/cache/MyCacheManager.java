package com.jdk21.config.cache;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.caffeine.CaffeineCache;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * user: pzy
 * date: 2025/9/1 14:02
 *  缓存管理器
 */
@Slf4j
public class MyCacheManager {

    @Getter
    private static final Map<String, CaffeineCache> cacheMap = new ConcurrentHashMap<>(16);


    public static void putValue(String key, CaffeineCache value) {
        cacheMap.put(key,value);
    }

    public static CaffeineCache getValue(String key) {
        return cacheMap.get(key);
    }

}
