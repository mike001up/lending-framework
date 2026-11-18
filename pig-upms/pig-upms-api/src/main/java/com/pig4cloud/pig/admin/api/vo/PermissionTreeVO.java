package com.pig4cloud.pig.admin.api.vo;

import java.util.List;

import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;

import lombok.Data;

@Data
public class PermissionTreeVO {
    private Long resourceId;
    private String name;
    private ResourceTypeEnum resourceType;
    private List<PermissionItemVO> permissions;
    private List<PermissionTreeVO> children;
}
