package com.pig4cloud.pig.common.datasource.tenant;

import com.pig4cloud.pig.common.core.context.TenantContextHolder;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

public class TenantRoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null) {
            throw new IllegalStateException(
                    "租户上下文为空，无法路由数据源。请检查 TENANT-ID Header 是否传递到业务服务");
        }
        return tenantId;
    }
}