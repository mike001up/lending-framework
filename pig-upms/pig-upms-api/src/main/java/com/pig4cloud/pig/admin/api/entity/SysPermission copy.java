package com.pig4cloud.pig.admin.api.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.pig4cloud.pig.common.core.constant.enums.IsDelEnum;
import com.pig4cloud.pig.common.core.constant.enums.PermissionStatusEnum;
import com.pig4cloud.pig.common.mybatis.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Schema(description = "权限资源")
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SysPermission extends BaseEntity {

	private static final long serialVersionUID = 1L;

	@TableId(value = "permission_id", type = IdType.ASSIGN_ID)
	@Schema(description = "权限id")
	private Long permissionId;

	@NotBlank(message = "客户端名称不能为空")
	@Schema(description = "client名称")
	private String clientName;

	@NotNull(message = "父级ID不能为空")
	@Schema(description = "父级id")
	private Long parentId;

	@Schema(description = "权限标识")
	private String permission;

	@NotBlank(message = "权限名称不能为空")
	@Schema(description = "权限名称")
	private String permName;

	@Schema(description = "权限编码")
	private String permCode;	

	@Schema(description = "描述")
	private String description;

	@Schema(description = "资源类型：menu/api")
	private String resourceType;

	@Schema(description = "资源类型：module/menu/button/api")
	private String nodeType;

	@Schema(description = "请求路径")
	private String path;

	@Schema(description = "请求方法")
	private String method;

	

	@Schema(description = "排序值")
	private Integer sortOrder;

	@Schema(description = "状态：enabled-启用，disabled-禁用")
	private PermissionStatusEnum status;


	@TableLogic(value = "'NO'", delval = "'YES'")
	@TableField(fill = FieldFill.INSERT)
	@Schema(description = "删除标记,YES:已删除,NO:正常")
	private IsDelEnum isDel;

}