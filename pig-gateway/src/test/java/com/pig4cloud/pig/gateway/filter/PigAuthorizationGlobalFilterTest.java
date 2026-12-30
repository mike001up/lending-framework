package com.pig4cloud.pig.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pig4cloud.pig.admin.api.dto.ApiRule;
import com.pig4cloud.pig.admin.api.feign.RemotePermService;
import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.gateway.config.GatewaySecurityProperties;
import com.pig4cloud.pig.gateway.support.PermissionCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.CacheManager;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PigAuthorizationFilterTest {

    private GatewaySecurityProperties securityProperties;
    private PermissionCacheService permissionCacheService;
    private PigAuthorizationFilter filter;

    @BeforeEach
    void setUp() {
        securityProperties = new GatewaySecurityProperties();
        securityProperties.setAuthorizeEnabled(true);
        securityProperties.setPermissionCacheTtlMs(300000);
        securityProperties.setPermissionCacheMaxSize(1000);

        permissionCacheService = mock(PermissionCacheService.class);

        // 以下 4 个依赖只为满足 6 参构造签名，filter 内部已不使用，不需要打桩
        ObjectProvider<RemotePermService> permServiceProvider = mock(ObjectProvider.class);
        @SuppressWarnings("unchecked")
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        CacheManager cacheManager = mock(CacheManager.class);
        ObjectMapper objectMapper = mock(ObjectMapper.class);

        filter = new PigAuthorizationFilter(
                securityProperties, permServiceProvider, redisTemplate,
                permissionCacheService, cacheManager, objectMapper);
    }

    // ---------- 基础分支 ----------

    @Test
    void getOrder_returnsAuthorizationOrder() {
        assertEquals(GatewayAttrConstants.GATEWAY_ORDER_FILTER_AUTHORIZATION, filter.getOrder());
    }

    @Test
    void filter_authorizeDisabled_passesThrough() {
        securityProperties.setAuthorizeEnabled(false);

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        verify(chain, times(1)).filter(any());
        verify(permissionCacheService, never()).loadRules();
    }

    @Test
    void filter_whitelistRequest_passesThrough() {
        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/auth/token/check_token").build());
        exchange.getAttributes().put(GatewayAttrConstants.GATEWAY_WHITELIST_ATTR, Boolean.TRUE);
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        verify(chain, times(1)).filter(any());
        verify(permissionCacheService, never()).loadRules();
    }

    @Test
    void filter_missingUsername_returns401() {
        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        verify(chain, never()).filter(any());
        verify(permissionCacheService, never()).loadRules();
    }

    // ---------- 规则匹配分支 ----------

    @Test
    void filter_adminUser_doesNotSkipAuth() {
        // 没有 admin 硬编码跳过，admin 也需要权限校验
        when(permissionCacheService.loadRules()).thenReturn(Mono.just(List.of(
                new ApiRule(null, "/admin/**", "admin_perm", "pig-upms"))));
        when(permissionCacheService.loadUserPermissions("admin"))
                .thenReturn(Mono.just(Set.of("admin_perm")));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "admin").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(any());
        verify(permissionCacheService, times(1)).loadRules();
        verify(permissionCacheService, times(1)).loadUserPermissions("admin");
    }

    @Test
    void filter_noMatchingRule_passesThrough() {
        when(permissionCacheService.loadRules()).thenReturn(Mono.just(List.of(
                new ApiRule(null, "/code/**", "codegen_view", "pig-upms"))));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "normal").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(any());
        verify(permissionCacheService, times(1)).loadRules();
        verify(permissionCacheService, never()).loadUserPermissions(any());
    }

    @Test
    void filter_matchingRuleWithEmptyPermission_passesThrough() {
        when(permissionCacheService.loadRules()).thenReturn(Mono.just(List.of(
                new ApiRule(null, "/admin/**", "", "pig-upms"))));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "normal").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(any());
        verify(permissionCacheService, times(1)).loadRules();
        verify(permissionCacheService, never()).loadUserPermissions(any());
    }

    @Test
    void filter_httpMethodMatching() {
        // 规则只匹配 POST，GET 请求应不匹配，直接放行
        when(permissionCacheService.loadRules()).thenReturn(Mono.just(List.of(
                new ApiRule("POST", "/admin/**", "sys_user_add", "pig-upms"))));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "normal").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(any());
        verify(permissionCacheService, never()).loadUserPermissions(any());
    }

    // ---------- 权限校验分支 ----------

    @Test
    void filter_userHasPermission_passesThrough() {
        when(permissionCacheService.loadRules()).thenReturn(Mono.just(List.of(
                new ApiRule(null, "/admin/**", "sys_user_view", "pig-upms"))));
        when(permissionCacheService.loadUserPermissions("normal"))
                .thenReturn(Mono.just(Set.of("sys_user_view", "sys_dept_view")));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "normal").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(any());
    }

    @Test
    void filter_userLacksPermission_returns403() {
        when(permissionCacheService.loadRules()).thenReturn(Mono.just(List.of(
                new ApiRule(null, "/admin/**", "sys_user_del", "pig-upms"))));
        when(permissionCacheService.loadUserPermissions("normal"))
                .thenReturn(Mono.just(Set.of("sys_user_view")));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "normal").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
        verify(chain, never()).filter(any());
    }

    // ---------- fail-close 分支（异常 → 503） ----------

    @Test
    void filter_loadRulesFails_returns503() {
        when(permissionCacheService.loadRules())
                .thenReturn(Mono.error(new IllegalStateException("Auth service error")));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "normal").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exchange.getResponse().getStatusCode());
        verify(chain, never()).filter(any());
    }

    @Test
    void filter_loadUserPermissionsFails_returns503() {
        when(permissionCacheService.loadRules()).thenReturn(Mono.just(List.of(
                new ApiRule(null, "/admin/**", "sys_user_view", "pig-upms"))));
        when(permissionCacheService.loadUserPermissions("normal"))
                .thenReturn(Mono.error(new IllegalStateException("Service error")));

        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/admin/user/info")
                        .header(SecurityConstants.HEADER_USERNAME, "normal").build());
        GatewayFilterChain chain = mock(GatewayFilterChain.class);

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exchange.getResponse().getStatusCode());
        verify(chain, never()).filter(any());
    }
}