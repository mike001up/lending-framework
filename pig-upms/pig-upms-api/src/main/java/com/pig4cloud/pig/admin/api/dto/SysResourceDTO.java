package com.pig4cloud.pig.admin.api.dto;

import com.baomidou.mybatisplus.annotation.*;
import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;
import com.pig4cloud.pig.common.core.validation.group.CreateGroup;
import com.pig4cloud.pig.common.core.validation.group.UpdateGroup;
import com.pig4cloud.pig.common.mybatis.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
public class SysResourceDTO {

    private Long resourceId;

    @NotBlank(groups = CreateGroup.class,message = "资源名称不能为空")
    @Schema(description = "资源名称")
    private String resourceName;

    @NotBlank(groups = CreateGroup.class,message = "资源类型不能为空")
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
