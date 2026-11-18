package com.pig4cloud.pig.common.core.context;

import com.alibaba.ttl.TransmittableThreadLocal;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TenantContextHolder {

    private static final ThreadLocal<Long> TENANT_HOLDER = new TransmittableThreadLocal<>();
    private static final Long DEFAULT_TENANT_ID = 1L;

    public static void setTenantId(Long tenantId) {
        TENANT_HOLDER.set(tenantId);
    }

    public static Long getTenantId() {
        return TENANT_HOLDER.get();
    }

    /**
     * 数据源路由/缓存专用：绝不返回 null，兜底默认租户
     */
    public static Long getTenantIdOrDefault() {
        Long tid = TENANT_HOLDER.get();
        if (tid == null) {
            log.warn("租户上下文为空，使用默认租户 ID={}", DEFAULT_TENANT_ID);
            return DEFAULT_TENANT_ID;
        }
        return tid;
    }

    public static void clear() {
        TENANT_HOLDER.remove();
    }
}