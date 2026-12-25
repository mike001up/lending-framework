package com.pig4cloud.pig.common.security.service;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.StrUtil;
import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.constant.enums.GrantTypeEnum;
import com.pig4cloud.pig.common.core.service.ServiceTokenCacheService;
import com.pig4cloud.pig.common.core.util.RedisUtils;
import com.pig4cloud.pig.common.security.dto.OAuth2AccessTokenDTO;
import com.pig4cloud.pig.common.security.feign.RemoteTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.nio.charset.StandardCharsets;

@Slf4j
// @Component
@RequiredArgsConstructor
public class ServiceTokenCacheServiceImpl implements ServiceTokenCacheService {

    private static final long TTL_SAFETY_MARGIN_SECONDS = 300L;
    private static final long MIN_TTL_SECONDS = 60L;
    private static final int LOCK_EXPIRE_SECONDS = 10;

    @Value("${pigx.service-token.client-id}")
    private String clientId;

    @Value("${pigx.service-token.client-secret}")
    private String clientSecret;

    @Value("${pigx.service-token.scope:server}")
    private String scope;

    private final RemoteTokenService remoteTokenService;

    /** 本地兜底 token，抢锁失败或远程异常时用，避免直接返回 null */
    private volatile String localFallbackToken;

    @Override
    public String getOrRefreshToken() {
        String cacheKey = cacheKey();

        // 1. 读缓存
        String cached = RedisUtils.get(cacheKey);
        if (StrUtil.isNotBlank(cached)) {
            localFallbackToken = cached;
            return cached;
        }

        // 2. 分布式锁
        String lockKey = cacheKey + ":lock";
        String lockVal = String.valueOf(System.nanoTime());
        boolean locked = false;
        try {
            locked = RedisUtils.getLock(lockKey, lockVal, LOCK_EXPIRE_SECONDS);
            if (!locked) {
                log.debug("服务令牌刷新中，使用本地兜底: clientId={}", clientId);
                return localFallbackToken;
            }

            // 3. 双重检查
            cached = RedisUtils.get(cacheKey);
            if (StrUtil.isNotBlank(cached)) {
                localFallbackToken = cached;
                return cached;
            }

            // 4. 调 auth
            OAuth2AccessTokenDTO resp = fetchTokenFromAuthServer();
            if (resp == null || StrUtil.isBlank(resp.getAccessToken())) {
                return localFallbackToken;
            }

            // 5. 按 expires_in 写缓存
            long expiresIn = resp.getExpiresIn() == null ? 3600L : resp.getExpiresIn();
            long ttl = Math.max(expiresIn - TTL_SAFETY_MARGIN_SECONDS, MIN_TTL_SECONDS);
            RedisUtils.set(cacheKey, resp.getAccessToken(), ttl);
            localFallbackToken = resp.getAccessToken();
            log.debug("服务令牌已刷新: clientId={}, expiresIn={}, ttl={}", clientId, expiresIn, ttl);
            return resp.getAccessToken();
        } catch (Exception e) {
            log.error("获取服务令牌异常，使用本地兜底: clientId={}", clientId, e);
            return localFallbackToken;
        } finally {
            if (locked) {
                RedisUtils.releaseLock(lockKey, lockVal);
            }
        }
    }

    private OAuth2AccessTokenDTO fetchTokenFromAuthServer() {
        try {
            String basicAuth = "Basic " + Base64.encode(
                    (clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", GrantTypeEnum.CLIENT_CREDENTIALS.getVal());
            formData.add("scope", scope);
            return remoteTokenService.clientToken(formData, basicAuth);
        } catch (Exception e) {
            log.error("获取客户端 Token 失败: clientId={}", clientId, e);
            return null;
        }
    }

    private String cacheKey() {
        return String.format(SecurityConstants.REDIS_KEY_SERVICE_TOKEN, clientId);
    }
}