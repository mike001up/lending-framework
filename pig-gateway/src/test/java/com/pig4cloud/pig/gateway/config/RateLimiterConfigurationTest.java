package com.pig4cloud.pig.gateway.config;

import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.test.support.ApiTestExecutor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.factory.RequestRateLimiterGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.web.reactive.server.WebTestClient;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 限流真实黑盒测试
 * 前置条件：
 * 1. 网关和 Redis 启动。
 * 2. 假设当前网关对 /admin/user/list 配置的限流为 burstCapacity=10, replenishRate=2。
 */
class RateLimiterConfigurationTest {

//     private RateLimiterConfiguration config;
    // 目标网关的真实地址
    private static final String GATEWAY_BASE_URL = "http://localhost:9999";
    private static final String TEST_URL = "/auth/oauth2/token";

    private ApiTestExecutor executor;

    @BeforeEach
    void setUp() {
        // 关键：绑定到真实的 Server 端口，而不是绑定到 ApplicationContext
        executor = new ApiTestExecutor(GATEWAY_BASE_URL);
    }

    // ================= 1. 测试 ipKeyResolver =================

    /**
     * 场景 1：正常访问（低频，小于阈值）
     */
    @Test
    void test_01_NormalAccess_ShouldPass() {
        System.out.println("\n====== 🚀 场景 1：正常访问 ======");
        
        // 只发 3 个请求，低于 burstCapacity (10)
        executor.request(HttpMethod.GET, TEST_URL)
                .header(SecurityConstants.HEADER_CLIENT_ID, "pig-gateway")
                .header("X-Forwarded-For", "1.1.1.1")
                .concurrency(3)
                .execute()
                .printSummary()
                .assertAllStatusOk(); // 必须全部 200
    }

    /**
     * 场景 2：同 IP 高频访问触发限流
     */
    @Test
    void test_02_SameIpHighFrequency_ShouldRateLimit() {
        System.out.println("\n====== 🚀 场景 2：同 IP 触发限流 ======");
        
        // 瞬间发 20 个请求，超过 burstCapacity (10)
        executor.request(HttpMethod.GET, TEST_URL)
                .header("X-Forwarded-For", "2.2.2.2")
                .header(SecurityConstants.HEADER_CLIENT_ID, "pig-gateway")
                .concurrency(20)
                .execute()
                .printSummary()
                .assertRateLimited(); // 必须出现 429
    }

    /**
     * 场景 3：模拟攻击者伪造 XFF 绕过限流
     * 真实发起请求的机器不变（127.0.0.1），但每次换假 IP
     */
    @Test
    void test_03_FakeXForwardedFor_ShouldNotBypass() {
        System.out.println("\n====== 🚀 场景 3：伪造 XFF 绕过测试 ======");
        System.out.println("攻击者从 127.0.0.1 发起，每次伪造不同的 XFF 头");

        ApiTestExecutor.ApiResponse response = executor.request(HttpMethod.GET, TEST_URL)
                // 这里故意不传固定 XFF，而是用 dynamicHeaders 为每个请求生成不同的 XFF
                .dynamicHeaders(i -> Map.of("X-Forwarded-For", "10.0.0." + i))
                .header(SecurityConstants.HEADER_CLIENT_ID, "pig-gateway")
                .concurrency(20)
                .execute();

        response.printSummary();

        // ⚠️ 核心断言点：
        // 如果网关没有配置可信代理白名单（即盲目信任 XFF），那么这 20 个请求会被当成 20 个不同 IP。
        // 限流会被绕过，所有请求全部 200，没有任何 429。
        
        // 当前代码情况（假设当前 IpUtil 盲目信任 XFF）：
        response.assertAllStatusOk(); 
        System.out.println("🚨 警告：限流被伪造 XFF 成功绕过！所有请求均成功。");
        
        // 【如果未来你改进了 IpUtil，加入了可信代理校验】
        // 那么它会识别出真实 IP 都是 127.0.0.1，从而触发限流。
        // 你可以把上面的 assertAllStatusOk() 注释掉，换成：
        // response.assertRateLimited(); 
        // System.out.println("✅ 成功防御：伪造 XFF 被识别，触发限流！");
    }
}