package com.pig4cloud.pig.admin.api.vo;

import java.util.Map;
import java.util.Set;

import com.pig4cloud.pig.common.core.data.DataScopeConfig;

import lombok.Data;

@Data
public class UserPermissionVO {
    private Set<String> buttons;
    private Set<String> permissionCodes;
    private Map<String, DataScopeConfig> dataScopes;
}
