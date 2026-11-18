package com.pig4cloud.pig.common.datasource.config;

import com.pig4cloud.pig.common.datasource.tenant.TenantDataSourceManager;
import com.pig4cloud.pig.common.datasource.tenant.TenantRoutingDataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class TenantDataSourceConfig {

    private final TenantDataSourceManager dataSourceManager;

    @Bean
    public DataSource dataSource() {
        TenantRoutingDataSource routing = new TenantRoutingDataSource() {
            @Override
            protected DataSource determineTargetDataSource() {
                Long tenantId = com.pig4cloud.pig.common.core.context
                        .TenantContextHolder.getTenantId();
                if (tenantId == null) {
                    throw new IllegalStateException("租户上下文为空，无法路由数据源");
                }
                return dataSourceManager.getDataSource(tenantId);
            }
        };
        // 必须设置一个默认目标数据源，否则 AbstractRoutingDataSource 初始化会失败
        routing.setDefaultTargetDataSource(dataSourceManager.getDataSource(1L));
        routing.setTargetDataSources(new HashMap<>());
        routing.afterPropertiesSet();
        return routing;
    }
}