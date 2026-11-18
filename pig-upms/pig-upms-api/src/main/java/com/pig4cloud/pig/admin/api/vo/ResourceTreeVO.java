package com.pig4cloud.pig.admin.api.vo;

import java.util.List;

import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;

import lombok.Data;

@Data
public class ResourceTreeVO {
    private Long resourceId;
    private String resourceName;
    private ResourceTypeEnum resourceType;
    private String path;
    private String icon;
    private List<ResourceTreeVO> children;
}
