package com.pig4cloud.pig.common.datasource.tenant;

import com.pig4cloud.pig.common.core.context.TenantContextHolder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TenantDataSourceConfigProvider {

    /**
     * 在业务服务中通过 Feign 调用 UPMS 获取租户数据源配置。
     * 这里给出接口签名，实现由你的 UPMS 客户端提供。
     */
    private final RemoteUpmsTenantClient upmsTenantClient;

    public TenantDataSourceConfig getConfig(Long tenantId) {
        // 调用 UPMS 获取配置，UPMS 侧需要携带内部认证 token
        return upmsTenantClient.getTenantDataSource(tenantId);
    }

    public List<Long> listAllTenantIds() {
        return upmsTenantClient.listAllTenantIds();
    }
}