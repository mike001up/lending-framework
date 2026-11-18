package com.pig4cloud.pig.common.datasource.tenant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TenantDataSourceConfig {
    private Long tenantId;
    private String url;
    private String username;
    private String password;
    private String driverClassName;
    private int maximumPoolSize;
    private int minimumIdle;
    private long connectionTimeout;
}