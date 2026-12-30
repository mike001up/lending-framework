package com.pig4cloud.pig.admin.api.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;
import com.pig4cloud.pig.common.mybatis.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * 约定
 * 1，所有 data 资源的都作为根节点，parentId = 0
 * 2，MENU资源作为树形进行组织，
 * 3，MENU和DATA是分开组织的。
 */
@Data
@TableName("sys_resource")
public class SysResource extends BaseEntity{

    @TableId(type = IdType.AUTO)
    @Schema(description = "资源ID")
    private Long resourceId;

    @Schema(description = "资源名称")
    private String resourceName;

    @Schema(description = "资源代码")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private String resourceCode;

    @Schema(description = "资源类型：MODULE/MENU/DATA")
    private ResourceTypeEnum resourceType;

    @Schema(description = "父节点ID")
    private Long parentId;

    @Schema(description = "前端路由或业务表名")
    private String path;

    @Schema(description = "图标")
    private String icon;

    @Schema(description = "排序")
    private Integer sortOrder;
}
