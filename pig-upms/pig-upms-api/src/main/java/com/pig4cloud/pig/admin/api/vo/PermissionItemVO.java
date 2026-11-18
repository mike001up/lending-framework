package com.pig4cloud.pig.admin.api.vo;

import lombok.Data;

@Data
public class PermissionItemVO {
    private Long permissionId;
    private String permissionCode;
    private String actionName;
}
