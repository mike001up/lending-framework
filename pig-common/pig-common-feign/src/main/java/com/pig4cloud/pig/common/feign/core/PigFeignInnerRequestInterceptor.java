package com.pig4cloud.pig.common.feign.core;

import cn.hutool.core.util.StrUtil;
import com.pig4cloud.pig.common.core.annotation.InternalFeign;
import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.service.ServiceTokenCacheService;
import com.pig4cloud.pig.common.feign.annotation.NoToken;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;

@Slf4j
public class PigFeignInnerRequestInterceptor implements RequestInterceptor, Ordered {

	private final ObjectProvider<ServiceTokenCacheService> tokenCacheServiceProvider;

	public PigFeignInnerRequestInterceptor(ObjectProvider<ServiceTokenCacheService> tokenCacheServiceProvider) {
		this.tokenCacheServiceProvider = tokenCacheServiceProvider;
	}

	@Override
	public void apply(RequestTemplate template) {
		Method method = template.methodMetadata().method();
		
		InternalFeign internalFeign = method.getAnnotation(InternalFeign.class);
		if (internalFeign == null) {
			internalFeign = method.getDeclaringClass().getAnnotation(InternalFeign.class);
		}
		if(template.url().contains("/permission/authorize-rules")){
			log.debug("Method declaring class: {}", method.getDeclaringClass().getName());
			log.debug("Method name: {}", method.getName());
			log.debug("Method annotations: {}", Arrays.toString(method.getAnnotations()));
			log.debug("Is bridge? {}", method.isBridge());
			log.debug("Is synthetic? {}", method.isSynthetic());
		}
		if (internalFeign != null) {
			template.header(SecurityConstants.FROM, SecurityConstants.FROM_IN);

			ServiceTokenCacheService tokenCacheService = tokenCacheServiceProvider.getIfAvailable();
        	String serviceToken = tokenCacheService == null ? null : tokenCacheService.getOrRefreshToken();
			if (StrUtil.isBlank(serviceToken)) {
            	// 拿不到 token 就不加 from 头，避免下游看到 from=Y 但没 token 的矛盾状态
            	log.warn("未获取到服务令牌，跳过内部认证头: url={}", template.url());
			} else {
				template.header(SecurityConstants.FROM, SecurityConstants.FROM_IN);
				if (!template.headers().containsKey(SecurityConstants.SERVICE_AUTHORIZATION)) {
					template.header(SecurityConstants.SERVICE_AUTHORIZATION, "Bearer " + serviceToken);
				}
			}
		}
		byte[] body = template.body();
		String bodyStr = body == null ? "" : new String(body, StandardCharsets.UTF_8);
		log.debug("Feign request: {} {}, headers: {}, body: {}", template.method(), template.url(), template.headers(), bodyStr);
	}


	@Override
	public int getOrder() {
		return Integer.MIN_VALUE;
	}

}
