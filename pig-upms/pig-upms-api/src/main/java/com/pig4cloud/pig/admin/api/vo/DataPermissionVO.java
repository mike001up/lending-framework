package com.pig4cloud.pig.admin.api.vo;

import java.util.List;

import lombok.Data;

@Data
public class DataPermissionVO {
    private Long resourceId;
    private String resourceName;
    private String tableName;
    private List<DataPermissionItemVO> permissions;
}
