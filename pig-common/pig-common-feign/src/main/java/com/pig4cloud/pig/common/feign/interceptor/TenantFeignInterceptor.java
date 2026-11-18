package com.pig4cloud.pig.common.feign.interceptor;

import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.context.TenantContextHolder;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TenantFeignInterceptor implements RequestInterceptor {

    // public static final String TENANT_HEADER = "TENANT-ID";

    @Override
    public void apply(RequestTemplate template) {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId != null) {
            template.header(SecurityConstants.TENANT_ID, String.valueOf(tenantId));
        }
    }
}
