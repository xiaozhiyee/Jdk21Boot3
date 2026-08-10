package com.jdk21.config.cache;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;


/**
 * user: pzy
 * date: 2025/12/3 17:34
 */
@Component
@Slf4j
public class MybatisCacheCleaner {

    @Resource
    private MybatisRedisCache redisCache;

    /**
     * 清除指定 Mapper 的缓存
     * @param mapperClass Mapper 接口类（如 JUserMallMapper.class）
     */
    public void cleanMapperCache(Class<?> mapperClass) {
        try {
            // 获取 Mapper 的命名空间（即全类名）
            String namespace = mapperClass.getName();
            // 创建自定义缓存实例（指定命名空间）
            redisCache.setId(namespace);
            // 手动触发清除
            redisCache.clear();
            log.info("手动清除缓存成功，命名空间：" + namespace);
        } catch (Exception e) {
            log.error("手动清除缓存失败：" ,e);
        }
    }
}
