/*
 * Copyright (c) 2020 pig4cloud Authors. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.pig4cloud.pig.gateway.config;

import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.util.IpUtil;

import cn.hutool.core.util.StrUtil;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.util.Objects;

/**
 * @author lengleng
 * @date 2019/2/1 路由限流配置
 */
@Configuration(proxyBeanMethods = false)
public class RateLimiterConfiguration {

    private static final String UNKNOWN = "unknown";

    /**
     * 1. 按客户端真实 IP 限流
     */
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            String ip = IpUtil.getIpAddress(exchange.getRequest());
            return Mono.just("limit:ip:" + (StrUtil.isNotBlank(ip) ? ip : UNKNOWN));
        };
    }

    /**
     * 2. 按客户会话（用户ID / 用户名）限流
     * 依赖 PigAuthenticationFilter 注入的 Header
     */
    @Primary
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            // 优先取用户ID，其次取用户名
            String userId = exchange.getRequest().getHeaders().getFirst(SecurityConstants.HEADER_USER_ID);
            String username = exchange.getRequest().getHeaders().getFirst(SecurityConstants.HEADER_USERNAME);
            
            String identity = StrUtil.isNotBlank(userId) ? userId : username;
            
            // 如果未登录（例如白名单接口），降级使用 IP 限流
            if (StrUtil.isBlank(identity)) {
                identity = IpUtil.getIpAddress(exchange.getRequest());
            }
            return Mono.just("limit:user:" + (StrUtil.isNotBlank(identity) ? identity : UNKNOWN));
        };
    }

    /**
     * 3. 按 URL 路径限流
     * 注意：按 URL 限流通常是限制整个系统的全局 QPS，因此 Key 就是 URL 本身
     */
    @Bean
    public KeyResolver pathKeyResolver() {
        return exchange -> {
            // String path = exchange.getRequest().getURI().getPath();
			String path = getPathPattern(exchange);
            return Mono.just("limit:path:" + path);
        };
    }

    /**
     * 4. 组合维度：IP + URL（防止单个 IP 疯狂刷某个特定接口）
     */
    @Bean
    public KeyResolver ipPathKeyResolver() {
        return exchange -> {
            String ip = IpUtil.getIpAddress(exchange.getRequest());
            // String path = exchange.getRequest().getURI().getPath();
			String path = getPathPattern(exchange);
            return Mono.just("limit:ip_path:" + ip + ":" + path);
        };
    }

    /**
     * 5. 组合维度：用户 + URL（防止单个已登录账号疯狂刷某个特定接口）
     */
    @Bean
    public KeyResolver userPathKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst(SecurityConstants.HEADER_USER_ID);
            String username = exchange.getRequest().getHeaders().getFirst(SecurityConstants.HEADER_USERNAME);
            String identity = StrUtil.isNotBlank(userId) ? userId : username;
            
            if (StrUtil.isBlank(identity)) {
                identity = IpUtil.getIpAddress(exchange.getRequest()); // 降级
            }
            // String path = exchange.getRequest().getURI().getPath();
			String path = getPathPattern(exchange);
            return Mono.just("limit:user_path:" + identity + ":" + path);
        };
    }

	/**
     * 提取路由 Path 模式（如 /admin/user/{id} 而不是 /admin/user/123）
     */
    private String getPathPattern(org.springframework.web.server.ServerWebExchange exchange) {
        // 获取网关匹配到的路由模板
        String pattern = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_PREDICATE_MATCHED_PATH_ATTR);
        
        // 兜底方案：如果拿不到（比如走了默认的 discovery locator），则用真实路径
        if (StrUtil.isBlank(pattern)) {
            pattern = exchange.getRequest().getURI().getPath();
        }
        
        // 去除路径末尾的 / 避免影响 Key
        if (pattern.endsWith("/") && pattern.length() > 1) {
            pattern = pattern.substring(0, pattern.length() - 1);
        }
        
        return pattern;
    }
}