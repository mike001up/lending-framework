package com.pig4cloud.pig.common.cache;

import cn.hutool.core.util.StrUtil;
import com.pig4cloud.pig.common.core.context.TenantContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.lang.Nullable;

import java.time.Duration;
import java.util.Map;

@Slf4j
public class RedisAutoCacheManager extends RedisCacheManager {

    public static final String SPLIT_FLAG = "#";

    public RedisAutoCacheManager(RedisCacheWriter cacheWriter, RedisCacheConfiguration defaultCacheConfiguration, Map<String, RedisCacheConfiguration> initialCacheConfigurations, boolean allowInFlightCacheCreation) {
        super(cacheWriter, defaultCacheConfiguration, initialCacheConfigurations, allowInFlightCacheCreation);
    }

    @Override
    public Cache getCache(String name) {
        // 带 #ttl 的交给 createRedisCache 统一处理，避免二次拼接租户
        if (name.contains(SPLIT_FLAG)) {
            return super.getCache(name);
        }
        return super.getCache(name + ":" + TenantContextHolder.getTenantIdOrDefault());
    }

    @Override
    protected RedisCache createRedisCache(String name, @Nullable RedisCacheConfiguration cacheConfig) {
        if (StrUtil.isBlank(name) || !name.contains(SPLIT_FLAG)) {
            return super.createRedisCache(name, cacheConfig);
        }
        String[] arr = name.split(SPLIT_FLAG);
        if (arr.length < 2) {
            return super.createRedisCache(name, cacheConfig);
        }
        
        String cacheName = arr[0] + ":" + TenantContextHolder.getTenantIdOrDefault();
        if (cacheConfig != null) {
            try {
                long ttl = Long.parseLong(arr[1]);
                if (ttl > 0) {
                    cacheConfig = cacheConfig.entryTtl(Duration.ofSeconds(ttl));
                }
            } catch (NumberFormatException e) {
                log.warn("缓存 TTL 解析失败, name={}, ttl={}", name, arr[1]);
            }
        }
        return super.createRedisCache(cacheName, cacheConfig);
    }
}