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
import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author lengleng
 * @date 2020/2/10
 */
@Data
@Schema(description = "资源信息前端角色展示对象")
public class ResourceVO implements Serializable{

	/**
	 * 资源ID
	 */
    private Long resourceId;

	/**
	 * 资源名称
	 */
    private String resourceName;

	/**
	 * 资源类型：MODULE/MENU/DATA
	 */
    private ResourceTypeEnum resourceType;

	/**
	 * 父节点ID
	 */
    private Long parentId;

	/**
	 * 前端路由或业务表名
	 */
    private String path;

	/**
	 * 菜单图标
	 */
    private String icon;

	/**
	 * 排序
	 */
    private Integer sortOrder;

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
	private String updateBy;

	/**
	 * 更新时间
	 */
	private Instant updateTime;

}
