package com.pig4cloud.pig.admin.api.entity;

import java.io.Serializable;
import java.util.List;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.pig4cloud.pig.common.core.data.ApiConfig;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;
import com.pig4cloud.pig.common.mybatis.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;


@Data
@TableName(value = "sys_permission", autoResultMap = true) // autoResultMap 必须加，用于解析 JSON
@Schema(description = "权限点表")
public class SysPermission extends BaseEntity implements Serializable {
    @TableId(type = IdType.AUTO)
    @Schema(description = "权限ID")
    private Long permissionId;

    @Schema(description = "资源ID")
    private Long resourceId;

    @Schema(description = "动作ID")
    private Long actionId;

    @Schema(description = "权限标识")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String permissionCode;

    @TableField(typeHandler = JacksonTypeHandler.class)
    @Schema(description = "前端按钮标识")
    private List<String> buttonCodes;

    @TableField(typeHandler = JacksonTypeHandler.class)
    @Schema(description = "后端API配置")
    private List<ApiConfig> apiConfigs;

    @TableField(typeHandler = JacksonTypeHandler.class)
    @Schema(description = "数据权限配置")
    private DataScopeConfig dataScope;
}