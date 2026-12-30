package com.pig4cloud.pig.gateway.support;
import cn.hutool.core.util.StrUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.pig4cloud.pig.admin.api.dto.ApiRule;
import com.pig4cloud.pig.admin.api.dto.PermissionDTO;
import com.pig4cloud.pig.admin.api.dto.UserInfo;
import com.pig4cloud.pig.admin.api.feign.RemotePermService;
import com.pig4cloud.pig.common.core.constant.CacheConstants;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.gateway.config.GatewaySecurityProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class PermissionCacheService {

    /** 与 upms @Cacheable(key="'all'") 完全对应，物理 key: PERMISSION_CACHE:1::all */
    private static final String RULE_KEY = "rules_all";

    private final CacheManager cacheManager;
    private final ObjectProvider<RemotePermService> remotePermServiceProvider;
    private final GatewaySecurityProperties securityProperties;

    /** 本地缓存：展开+排序后的 ApiRule（匹配用） */
    private final Cache<String, List<ApiRule>> localRuleCache;
    /** 本地缓存：用户权限码集合 */
    private final Cache<String, Set<String>> localUserPermCache;

    public PermissionCacheService(CacheManager cacheManager,
                                  ObjectProvider<RemotePermService> remotePermServiceProvider,
                                  GatewaySecurityProperties securityProperties) {
        this.cacheManager = cacheManager;
        this.remotePermServiceProvider = remotePermServiceProvider;
        this.securityProperties = securityProperties;

        this.localRuleCache = Caffeine.newBuilder()
                .expireAfterWrite(securityProperties.getRuleLocalTtlMs(), TimeUnit.MILLISECONDS)
                .maximumSize(1)
                .build();
        this.localUserPermCache = Caffeine.newBuilder()
                .expireAfterWrite(securityProperties.getPermissionCacheTtlMs(), TimeUnit.MILLISECONDS)
                .maximumSize(securityProperties.getPermissionCacheMaxSize())
                .build();
    }

    /** 规则：本地 Caffeine → 共享 Redis（经 CacheManager）→ miss 时 Feign 回源并写回 Redis */
    public Mono<List<ApiRule>> loadRules() {
        List<ApiRule> local = localRuleCache.getIfPresent(RULE_KEY);
        if (local != null) {
            log.debug("[CacheCheck] 规则命中本地缓存, size={}", local.size());
            return Mono.just(local);
        }
        return Mono.fromCallable(() -> {
            org.springframework.cache.Cache cache = cacheManager.getCache(CacheConstants.PERMISSION_CACHE);
            if (cache == null) {
                throw new IllegalStateException("PERMISSION_CACHE 未配置");
            }
            // cache.get(key, callable)：Redis 命中返回 DTO；miss 时 callable 回源并写回
            List<PermissionDTO> dtos = cache.get(CacheConstants.PERMISSION_CACHE_ALL_PERMISSION, () -> {
                log.debug("[CacheCheck] Redis 未命中，Feign 回源");
                RemotePermService svc = remotePermServiceProvider.getIfAvailable();
                if (svc == null) {
                    throw new IllegalStateException("RemotePermService 不可用");
                }
                R<List<PermissionDTO>> r = svc.getAuthorizeRules();
                if (r == null || r.getCode() != 0 || r.getData() == null) {
                    // ⚠️ 必须抛异常，返回空列表会被写进 Redis 导致 fail-open
                    throw new IllegalStateException("加载授权规则失败");
                }
                return r.getData();
            });
            List<ApiRule> rules = expandAndSort(dtos);
            localRuleCache.put(RULE_KEY, rules);
            return rules;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /** 用户权限：本地 Caffeine → Feign（不共享 Redis，username/userId key 不一致） */
    public Mono<Set<String>> loadUserPermissions(String username) {
        Set<String> local = localUserPermCache.getIfPresent(String.format(CacheConstants.CACHE_KEY_UPMS_PERMISSION_USER, username));
        if (local != null) {
            return Mono.just(local);
        }
        return Mono.fromCallable(() -> {
            RemotePermService svc = remotePermServiceProvider.getIfAvailable();
            if (svc == null) {
                throw new IllegalStateException("RemotePermService 不可用");
            }
            R<UserInfo> r = svc.getUserInfo(username);
            if (r == null || r.getCode() != 0 || r.getData() == null) {
                throw new IllegalStateException("加载用户权限失败");
            }
            String[] perms = r.getData().getPermissions();
            Set<String> set = (perms == null || perms.length == 0)
                    ? Collections.emptySet()
                    : new HashSet<>(Arrays.asList(perms));
            localUserPermCache.put(String.format(CacheConstants.CACHE_KEY_UPMS_PERMISSION_USER, username), set);
            return set;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private List<ApiRule> expandAndSort(List<PermissionDTO> dtos) {
        if (dtos == null || dtos.isEmpty()) {
            return Collections.emptyList();
        }
        return dtos.stream()
                .filter(p -> p.getApiConfigs() != null)
                .flatMap(p -> p.getApiConfigs().stream()
                        .filter(c -> StrUtil.isNotBlank(c.getPath()))
                        .map(c -> new ApiRule(
                                c.getMethod() == null ? null : c.getMethod().toUpperCase(),
                                c.getPath(),
                                p.getPermissionCode(),
                                c.getProvider()
                            )))
                .sorted(Comparator
                        .<ApiRule>comparingInt(a -> placeholderCount(a.getPath()))
                        .thenComparing(Comparator
                                .<ApiRule>comparingInt(a -> a.getPath().length())
                                .reversed()))
                .toList();
    }

    private int placeholderCount(String path) {
        int n = 0;
        for (int i = 0; i < path.length(); i++) {
            if (path.charAt(i) == '{') n++;
        }
        return n;
    }

    public void evictLocalRules() {
        localRuleCache.invalidateAll();
    }

    public void evictLocalUserPerm(String username) {
        localUserPermCache.invalidate(username);
    }
}