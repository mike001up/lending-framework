/*
 *    Copyright (c) 2018-2025, lengleng All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * Redistributions of source code must retain the above copyright notice,
 * this list of conditions and the following disclaimer.
 * Redistributions in binary form must reproduce the above copyright
 * notice, this list of conditions and the following disclaimer in the
 * documentation and/or other materials provided with the distribution.
 * Neither the name of the pig4cloud.com developer nor the names of its
 * contributors may be used to endorse or promote products derived from
 * this software without specific prior written permission.
 * Author: lengleng (wangiegie@gmail.com)
 */

package com.pig4cloud.pig.admin.api.vo;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

import com.pig4cloud.pig.admin.api.dto.ActionDTO;
import com.pig4cloud.pig.admin.api.dto.SysResourceDTO;
import com.pig4cloud.pig.common.core.data.ApiConfig;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 权限点 前端角色展示对象
 * @author lengleng
 * @date 2020/2/10
 */
@Data
public class PermissionVO implements Serializable{

	private static final long serialVersionUID = 1L;
	/**
	 * 权限id
	 */
	private Long permissionId;
	/**
	 * 资源
	 */
	private ResourceVO resource;
	/**
	 * 动作
	 */
	private ActionVO action;
	/**
	 * 权限标识
	 */
	private String permissionCode;
	/**
	 * 前端按钮标识
	 */
	private List<String> buttonCodes;
	/**
	 * 后端API配置
	 */
	private List<ApiConfig> apiConfigs;
	/**
	 * 数据权限配置
	 */
	private DataScopeConfig dataScope;
	/**
	 * 创建者
	 */
	private String createBy;
	/**
	 * 创建时间
	 */
	private Instant createTime;
	/**
	 * 更新者
	 */
	@Schema(description = "更新人")
	private String updateBy;
	/**
	 * 更新时间
	 */
	private Instant updateTime;
}
