package com.pig4cloud.pig.gateway.filter;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;

import com.pig4cloud.pig.common.core.constant.CommonConstants;
import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.exception.ErrorCodes;
import com.pig4cloud.pig.common.core.util.IpUtil;
import com.pig4cloud.pig.common.core.util.MsgUtils;
import com.pig4cloud.pig.gateway.config.GatewaySecurityProperties;

import io.lettuce.core.dynamic.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Slf4j
public class PigDeniedUrlGlobalFilter implements GlobalFilter, Ordered {

    private final GatewaySecurityProperties securityProperties;

    private final AntPathMatcher matcher = new AntPathMatcher();

    //请求ID, 暂时没有实现，
    private String requestId = "";
    public PigDeniedUrlGlobalFilter(GatewaySecurityProperties securityProperties) {
		this.securityProperties = securityProperties;
	}
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        ServerHttpRequest request = exchange.getRequest();
        String remoteIP = IpUtil.getIpAddress(request);
        for (String pattern : securityProperties.getDeniedUrls()) {
            if (matcher.match(pattern, path)) {
                log.error(CommonConstants.DEBUG_PREFIX + "请求资源不可访问: {}", 
                                    requestId,
									path
                                );
			    return writeForbiddenResponse(request, exchange, path);
            }
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
         // 尽早执行，在鉴权过滤器之前
        return GatewayAttrConstants.GATEWAY_ORDER_FILTER_DENIED_URL;
    }

    private Mono<Void> writeForbiddenResponse(ServerHttpRequest request, ServerWebExchange exchange,
			String path) {
		String acceptLang = request.getHeaders().getFirst("Accept-Language");
		if (acceptLang == null || acceptLang.isEmpty() || acceptLang.equals("zh-cn")) {
			acceptLang = "zh_CN";
		}
		return writeErrorResponse(exchange, HttpStatus.FORBIDDEN,
				MsgUtils.getMessageByLang(ErrorCodes.SYS_AUTH_PATH_UNAVAILABLE, acceptLang, path));
	}

    private Mono<Void> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String message) {
            exchange.getResponse().setStatusCode(status);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            String body = String.format("{\"code\":%d,\"msg\":\"%s\"}", status.value(), message.replace("\"", "\\\""));
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
            return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
