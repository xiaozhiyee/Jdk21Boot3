package com.jdk21.config.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.jdk21.comment.beanUtils.SpringBeanUtils;
import com.jdk21.comment.cache.RedisCacheUtil;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.cache.Cache;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Component
@Slf4j
//@DependsOn("redisCacheUtil")
public class MybatisRedisCache implements Cache {

    @Setter
    public String id;
    private final ReadWriteLock readWriteLock = new ReentrantReadWriteLock();
    public static final String CACHE_PREFIX = "mybatis-cache:";

    private RedisCacheUtil redisCacheUtil;
    private ExecutorService threadPoolUtil;
    private Executor asyncTaskExecutor;

    public MybatisRedisCache() {
    }

    public MybatisRedisCache(String id) {
        if (id == null) {
            throw new IllegalArgumentException("Cache instances require an ID");
        }
        this.id = id;
        init(id);
    }


    /**
     * 延迟初始化RedisCacheUtil（第一次使用时初始化，加双重检查锁）
     */
    private RedisCacheUtil getRedisCacheUtil() {
        if (redisCacheUtil == null) {
            synchronized (this) {
                if (redisCacheUtil == null) {
                    try {
                        this.redisCacheUtil = SpringBeanUtils.getBean(RedisCacheUtil.class);
                    } catch (Exception e) {
                        // 兜底：初始化失败时抛明确异常，便于排查
                        throw new RuntimeException("初始化RedisCacheUtil失败，请检查Redis配置/Bean是否存在", e);
                    }
                }
            }
        }
        return redisCacheUtil;
    }


    /**
     * 延迟初始化线程池（第一次使用时初始化）
     */
    private ExecutorService getThreadPoolUtil() {
        if (threadPoolUtil == null) {
            synchronized (this) {
                if (threadPoolUtil == null) {
                    try {
                        this.threadPoolUtil = SpringBeanUtils.getBean("threadPoolUtil", ExecutorService.class);
                    } catch (Exception e) {
                        throw new RuntimeException("初始化threadPoolUtil失败，请检查线程池Bean配置", e);
                    }
                }
            }
        }
        return threadPoolUtil;
    }

    /**
     * 使用虚拟线程池
     * @return
     */
    private Executor getVirThreadPoolUtil() {
        if (asyncTaskExecutor != null) {
            return asyncTaskExecutor;
        }
        asyncTaskExecutor=SpringBeanUtils.getBean("asyncTaskExecutor", TaskExecutorAdapter.class);
        return asyncTaskExecutor;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public void putObject(Object o, Object o1) {
        try {
            if (o1 != null) {
                getVirThreadPoolUtil().execute(() -> {
                    Objects.requireNonNull(MyCacheManager.getValue(this.id)).put(CACHE_PREFIX + id + ":" + o, o1);
                    getRedisCacheUtil().set(CACHE_PREFIX + id + ":" + o, o1, 60L);
                });
            }
        }catch (Exception e){
            log.error("putObject error",e);
            Objects.requireNonNull(MyCacheManager.getValue(this.id)).put(CACHE_PREFIX + id + ":" + o, o1);
            getRedisCacheUtil().set(CACHE_PREFIX + id + ":" + o, o1, 60L);
        }
    }

    @Override
    public Object getObject(Object o) {
        try {
            if (o != null) {
                org.springframework.cache.Cache.ValueWrapper valueWrapper = Objects.requireNonNull(MyCacheManager.getValue(this.id))
                        .get(CACHE_PREFIX + id + ":" + o);
                if (valueWrapper != null) {
                    return valueWrapper.get();
                }
                Object o1 = getRedisCacheUtil().get(CACHE_PREFIX + id + ":" + o);
                if (o1 != null) {
                    Objects.requireNonNull(MyCacheManager.getValue(this.id)).put(CACHE_PREFIX + id + ":" + o, o1);
                }
                return o1;
            }
        } catch (Exception e) {
            log.error("getObject error",e);
        }
        return null;
    }

    @Override
    public Object removeObject(Object o) {
        try {
            if (o != null) {
                Objects.requireNonNull(MyCacheManager.getValue(this.id)).evict(CACHE_PREFIX + id + ":" + o);
                getRedisCacheUtil().del(CACHE_PREFIX + id + ":" + o);
            }
        } catch (Exception e) {
            log.error("removeObject error",e);
        }
        return null;
    }

    @Override
    public void clear() {
        Objects.requireNonNull(MyCacheManager.getValue(this.id)).clear();
        getRedisCacheUtil().delByPrefix(CACHE_PREFIX + id + ":*");
    }

    @Override
    public int getSize() {
        return redisCacheUtil.dbSize();
    }

    @Override
    public ReadWriteLock getReadWriteLock() {
        return this.readWriteLock;
    }

    /**
     * 清除本地缓存
     */
    public void clearCache() {
        Map<String, CaffeineCache> cacheMap = MyCacheManager.getCacheMap();
        for (Map.Entry<String, CaffeineCache> entry : cacheMap.entrySet()) {
            entry.getValue().clear();
        }
    }


    /**
     * 初始化缓存管理器
     * @param id
     */
    private void init(String id) {
        CaffeineCache cache = MyCacheManager.getValue(id);
        if (cache == null) {
            com.github.benmanes.caffeine.cache.Cache<Object, Object> build = Caffeine.newBuilder()
                    //初始化容量
                    .initialCapacity(100)
                    //最大容量
                    .maximumSize(500)
                    //过期时间
                    .expireAfterWrite(60, TimeUnit.SECONDS)
                    //打开数据收集功能
                    .recordStats().build();
            CaffeineCache caffeineCache = new CaffeineCache(id, build);
            MyCacheManager.putValue(id, caffeineCache);
        }
    }


    /**
     * 清除指定 Mapper 的缓存
     * @param mapperClass Mapper 接口类（如 JUserMallMapper.class）
     */
    public void cleanMapperCache(Class<?> mapperClass) {
        try {
            // 获取 Mapper 的命名空间（即全类名）
            String namespace = mapperClass.getName();
            // 创建自定义缓存实例（指定命名空间）
            MybatisRedisCache cache = new MybatisRedisCache(namespace);
            // 手动触发清除
            cache.clear();
            System.out.println("手动清除缓存成功，命名空间：" + namespace);
        } catch (Exception e) {
            System.err.println("手动清除缓存失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
