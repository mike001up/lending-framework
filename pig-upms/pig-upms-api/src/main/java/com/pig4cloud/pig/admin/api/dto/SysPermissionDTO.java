package com.pig4cloud.pig.admin.api.dto;

import java.io.Serializable;
import java.util.List;

import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;
import com.pig4cloud.pig.common.core.constant.enums.PermissionStatusEnum;
import com.pig4cloud.pig.common.core.data.ApiConfig;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;
import com.pig4cloud.pig.common.core.validation.group.CreateGroup;
import com.pig4cloud.pig.common.core.validation.group.UpdateGroup;
import com.pig4cloud.pig.common.mybatis.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Schema(description = "权限点")
public class SysPermissionDTO implements Serializable{

	private static final long serialVersionUID = 1L;

	@Schema(description = "权限id")
	@NotNull(groups = UpdateGroup.class,message = "权限ID不能为空")
	private Long permissionId;

	@NotBlank(groups = CreateGroup.class,message = "权限名称不能为空")
	@Schema(description = "资源ID")
	private Long resourceId;

	@NotBlank(groups = CreateGroup.class,message = "动作ID不能为空")
	@Schema(description = "动作ID")
	private Long actionId;

	@NotBlank(groups = CreateGroup.class,message = "权限标识不能为空")
	@Schema(description = "权限标识")
	private String permissionCode;

	@Schema(description = "前端按钮标识")
	private List<String> buttonCodes;

	@Schema(description = "后端API配置")
	@NotNull(groups = CreateGroup.class,message = "资源类型不能为空")
	private List<ApiConfig> apiConfigs;

	@Schema(description = "数据权限配置")
	private DataScopeConfig dataScope;

}