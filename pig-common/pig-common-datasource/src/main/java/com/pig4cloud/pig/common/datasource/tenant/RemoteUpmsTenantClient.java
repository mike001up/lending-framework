package com.pig4cloud.pig.common.datasource.tenant;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;


import java.util.List;

@FeignClient(
        contextId = "upmsTenantClient",
        value = "pig-upms-biz",
        path = "/tenant/datasource"
)
public interface RemoteUpmsTenantClient {

    /**
     * 获取指定租户的数据源配置（密码已解密）
     */
    @GetMapping("/{tenantId}")
    TenantDataSourceConfig getTenantDataSource(@PathVariable("tenantId") Long tenantId);

    /**
     * 列出所有需要动态数据源的租户ID
     */
    @GetMapping("/all-tenant-ids")
    List<Long> listAllTenantIds();
}
