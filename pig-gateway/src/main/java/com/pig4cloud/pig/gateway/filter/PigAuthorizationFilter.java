package com.pig4cloud.pig.gateway.filter;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;

import com.alibaba.nacos.client.naming.utils.CollectionUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.pig4cloud.pig.admin.api.dto.ApiRule;
import com.pig4cloud.pig.admin.api.dto.PermissionDTO;
import com.pig4cloud.pig.admin.api.dto.UserInfo;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.common.core.constant.CacheConstants;
import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.gateway.config.GatewaySecurityProperties;
import com.pig4cloud.pig.gateway.support.PermissionCacheService;
import com.pig4cloud.pig.admin.api.feign.RemotePermService;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.CacheManager;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
public class PigAuthorizationFilter implements GlobalFilter, Ordered {

    private final GatewaySecurityProperties securityProperties;
    private final ObjectProvider<RemotePermService> remotePermServiceProvider;
    private final RedisTemplate<String, Object> redisTemplate;
    private final CacheManager cacheManager;
    private final ObjectMapper objectMapper;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final PermissionCacheService permissionCacheService;

    // 本地缓存：用户权限
    private final Cache<String, Set<String>> permissionCache;
    // 本地缓存：授权规则（使用 Caffeine 作为二级缓存）
    private final Cache<String, List<ApiRule>> ruleCache;

    // Redis 缓存键
    // private static final String REDIS_RULE_KEY = CacheConstants.GATEWAY_PREFIX + "authorize_rules";
    // private static final String REDIS_USER_PERM_PREFIX = CacheConstants.GATEWAY_PREFIX + "user_permissions:";

    // 规则加载状态（用于判断是否需要刷新）
    private volatile long authorizeRulesLastLoadTime = 0;

    public PigAuthorizationFilter(GatewaySecurityProperties securityProperties,
                                  ObjectProvider<RemotePermService> remotePermServiceProvider,
                                  RedisTemplate<String, Object> redisTemplate,
                                  PermissionCacheService permissionCacheService,
                                  CacheManager cacheManager,
                                  ObjectMapper objectMapper) {
        this.securityProperties = securityProperties;
        this.remotePermServiceProvider = remotePermServiceProvider;
        this.redisTemplate = redisTemplate;
        this.permissionCacheService = permissionCacheService;
        this.cacheManager = cacheManager;
        this.objectMapper = objectMapper;

        this.permissionCache = Caffeine.newBuilder()
                .expireAfterWrite(securityProperties.getPermissionCacheTtlMs(), TimeUnit.MILLISECONDS)
                .maximumSize(securityProperties.getPermissionCacheMaxSize())
                .build();

        this.ruleCache = Caffeine.newBuilder()
                .expireAfterWrite(securityProperties.getPermissionCacheTtlMs(), TimeUnit.MILLISECONDS)
                .maximumSize(1)  // 只缓存一份规则
                .build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!securityProperties.isAuthorizeEnabled()) {
            return chain.filter(exchange);
        }

        if (Boolean.TRUE.equals(exchange.getAttribute(GatewayAttrConstants.GATEWAY_WHITELIST_ATTR))) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String requestPath = request.getURI().getPath();
        HttpMethod httpMethod = request.getMethod();

        String username = request.getHeaders().getFirst(SecurityConstants.HEADER_USERNAME);
        if (StrUtil.isBlank(username)) {
            log.warn("鉴权失败: 请求缺少用户标识, path: {}", requestPath);
            return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "缺少用户身份信息");
        }

        // 获取授权规则（两级缓存）
        return permissionCacheService.loadRules()
                .flatMap(rules -> authorize(exchange, chain, rules, requestPath, httpMethod, username))
                // fail-close：规则/用户权限加载失败统一 503，绝不放行
                .onErrorResume(ex -> {
                    log.error("鉴权异常, path={}", requestPath, ex);
                    return writeErrorResponse(exchange, HttpStatus.SERVICE_UNAVAILABLE, "鉴权服务异常");
                });
    }

    private Mono<Void> authorize(ServerWebExchange exchange, GatewayFilterChain chain,
                                 List<ApiRule> rules, String requestPath,
                                 HttpMethod httpMethod, String username) {
        ApiRule matched = findMatchedRule(rules, requestPath, httpMethod);
        if (matched == null) {
            return chain.filter(exchange);
        }
        String required = matched.getPermissionCode();
        if (StrUtil.isBlank(required)) {
            return chain.filter(exchange);
        }
        return permissionCacheService.loadUserPermissions(username)
                .flatMap(perms -> perms.contains(required)
                        ? chain.filter(exchange)
                        : writeErrorResponse(exchange, HttpStatus.FORBIDDEN, "权限不足"));
    }

    private ApiRule findMatchedRule(List<ApiRule> rules, String requestPath, HttpMethod httpMethod) {
        for (ApiRule rule : rules) {
            if (!pathMatcher.match(rule.getPath(), requestPath)) continue;
            if (StrUtil.isBlank(rule.getMethod())
                    || rule.getMethod().equalsIgnoreCase(httpMethod.name())) {
                return rule;
            }
        }
        return null;
    }

    private Mono<Void> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String msg) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = String.format("{\"code\":%d,\"msg\":\"%s\"}", status.value(), msg.replace("\"", "\\\""));
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return GatewayAttrConstants.GATEWAY_ORDER_FILTER_AUTHORIZATION;
    }
}