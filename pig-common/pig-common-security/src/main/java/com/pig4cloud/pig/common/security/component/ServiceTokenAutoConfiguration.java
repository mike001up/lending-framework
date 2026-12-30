package com.pig4cloud.pig.common.security.component;

import com.pig4cloud.pig.common.core.service.ServiceTokenCacheService;
import com.pig4cloud.pig.common.security.feign.RemoteTokenService;
import com.pig4cloud.pig.common.security.service.RemoteServiceAuthClient;
import com.pig4cloud.pig.common.security.service.ServiceTokenCacheServiceImpl;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(RedisTemplate.class) // 仅当 RedisTemplate 存在时才生效
// @RequiredArgsConstructor
public class ServiceTokenAutoConfiguration {
    @Bean
    public ServiceTokenCacheService serviceTokenCacheService(RemoteTokenService remoteTokenService) {
        return new ServiceTokenCacheServiceImpl(remoteTokenService);
    }
    @Bean
    @ConditionalOnProperty(name = "pigx.service-auth.enabled", havingValue = "true")
    @ConditionalOnMissingBean
    public LocalServiceAuthCache localServiceAuthCache(
            ObjectProvider<RemoteServiceAuthClient> remoteAuthClientProvider) {
        return new LocalServiceAuthCache(remoteAuthClientProvider);
    }
}
