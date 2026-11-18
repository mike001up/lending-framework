package com.pig4cloud.pig.common.mybatis.config;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.pig4cloud.pig.common.core.context.TenantContextHolder;
// import com.pig4cloud.pig.common.data.tenant.PigTenantLineHandler;

import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration
@ConditionalOnProperty(
        name = "pig.tenant.line.enable",
        havingValue = "true",
        matchIfMissing = false    // 默认不开启：业务服务不配就是不装配
)
public class TenantLineConfig {

    @Bean
    @Order(20)   // 在分页之前，确保 COUNT 语句带租户条件
    public InnerInterceptor tenantLineInnerInterceptor() {
        return new TenantLineInnerInterceptor(new TenantLineHandler() {
            @Override
            public Expression getTenantId() {
                Long tenantId = TenantContextHolder.getTenantId();
                if (tenantId == null) {
                    throw new IllegalStateException("租户上下文为空，拒绝执行 SQL");
                }
                return new LongValue(tenantId);
            }

            @Override
            public String getTenantIdColumn() {
                return "tenant_id";
            }

            @Override
            public boolean ignoreTable(String tableName) {
                return "sys_tenant".equalsIgnoreCase(tableName)
                        || "sys_tenant_datasource".equalsIgnoreCase(tableName);
            }
        });
    }
}