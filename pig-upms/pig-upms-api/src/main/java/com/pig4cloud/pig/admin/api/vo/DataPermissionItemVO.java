package com.pig4cloud.pig.admin.api.vo;

import com.pig4cloud.pig.common.core.data.DataScopeConfig;

import lombok.Data;

@Data
public class DataPermissionItemVO {
    private Long permissionId;
    private String permissionCode;
    private String actionName;
    private DataScopeConfig dataScope;
}
