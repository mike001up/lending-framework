package com.pig4cloud.pig.gateway.config;

import com.pig4cloud.pig.common.cache.RedisAutoCacheManager;
import com.pig4cloud.pig.common.core.constant.CacheConstants;
import com.pig4cloud.pig.common.core.context.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CacheIntegrationChecker implements ApplicationRunner {

    private final CacheManager cacheManager;

    @Override
    public void run(ApplicationArguments args) {
        // ① 类型检查（保留）
        if (!(cacheManager instanceof RedisAutoCacheManager)) {
            throw new IllegalStateException(
                    "[CacheCheck] CacheManager 不是 RedisAutoCacheManager，实际: "
                            + cacheManager.getClass().getName());
        }
        log.info("[CacheCheck] CacheManager 类型: {}", cacheManager.getClass().getName());

        // ② getCache 检查（保留）
        Cache cache = cacheManager.getCache(CacheConstants.PERMISSION_CACHE);
        if (cache == null) {
            throw new IllegalStateException("[CacheCheck] PERMISSION_CACHE 无法获取");
        }

        // ③ 读写自检：用唯一 key + 先清后写，失败不阻塞启动，只打 warn
        String probeKey = "__gateway_cache_probe__:" + System.nanoTime();   // ← 唯一 key，避免和旧数据冲突
        try {
            // 用 HashMap 而不是 List.of（上一轮的坑）
            Map<String, Object> probe = new HashMap<>();
            probe.put("status", "ok");
            probe.put("ts", System.currentTimeMillis());
            cache.put(probeKey, probe);

            Cache.ValueWrapper wrapper = cache.get(probeKey);
            if (wrapper == null || wrapper.get() == null) {
                throw new IllegalStateException("[CacheCheck] 写入后读不到，序列化器可能不匹配");
            }
            log.info("[CacheCheck] 读写自检通过, value={}", wrapper.get());
        } catch (Exception e) {
            // ④ 自检失败只 warn，不阻塞启动——真正的对齐验证靠业务数据（PERMISSION_CACHE:1::all）
            log.warn("[CacheCheck] 读写自检失败（不影响启动，请人工确认序列化器）", e);
        } finally {
            // ⑤ 显式清理 probe，并且吞掉 evict 的异常
            try {
                cache.evict(probeKey);
            } catch (Exception ignored) {
                // evict 失败不影响启动，唯一 key 靠 TTL 自然过期
            }
        }

        // ⑥ 提示物理 key 格式，方便 redis-cli 对照
        log.info("[CacheCheck] 期望物理 key 前缀: {}:{}::，请用 redis-cli KEYS '{}:{}*' 对照",
                CacheConstants.PERMISSION_CACHE,
                TenantContextHolder.getTenantIdOrDefault(),
                CacheConstants.PERMISSION_CACHE,
                TenantContextHolder.getTenantIdOrDefault());
    }
}