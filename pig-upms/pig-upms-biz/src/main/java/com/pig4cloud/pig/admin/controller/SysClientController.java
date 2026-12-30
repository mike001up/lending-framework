/*
 *
 *      Copyright (c) 2018-2025, lengleng All rights reserved.
 *
 *  Redistribution and use in source and binary forms, with or without
 *  modification, are permitted provided that the following conditions are met:
 *
 * Redistributions of source code must retain the above copyright notice,
 *  this list of conditions and the following disclaimer.
 *  Redistributions in binary form must reproduce the above copyright
 *  notice, this list of conditions and the following disclaimer in the
 *  documentation and/or other materials provided with the distribution.
 *  Neither the name of the pig4cloud.com developer nor the names of its
 *  contributors may be used to endorse or promote products derived from
 *  this software without specific prior written permission.
 *  Author: lengleng (wangiegie@gmail.com)
 *
 */

package com.pig4cloud.pig.admin.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.EnumUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pig4cloud.pig.admin.api.dto.ApiRule;
import com.pig4cloud.pig.admin.api.dto.SysOauthClientDTO;
import com.pig4cloud.pig.admin.api.entity.SysOauthClientDetails;
import com.pig4cloud.pig.admin.api.vo.PermissionVO;
import com.pig4cloud.pig.admin.api.vo.SysOauthClientVO;
import com.pig4cloud.pig.admin.convertor.ClientConverter;
import com.pig4cloud.pig.admin.service.SysOauthClientDetailsService;
import com.pig4cloud.pig.common.core.constant.enums.ClientStatusEnum;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.common.core.validation.group.CreateGroup;
import com.pig4cloud.pig.common.core.validation.group.UpdateGroup;
import com.pig4cloud.pig.common.log.annotation.SysLog;
import com.pig4cloud.pig.common.security.annotation.HasPermission;
import com.pig4cloud.pig.common.security.annotation.Inner;
import com.pig4cloud.pig.common.security.annotation.RequireServiceAuth;
import com.pig4cloud.pig.common.security.dto.ClientRegisteredDTO;
import com.pig4cloud.plugin.excel.annotation.ResponseExcel;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.util.AntPathMatcher;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author lengleng
 * @since 2018-05-15
 */
@RestController
@AllArgsConstructor
@RequestMapping("/client")
@Tag(description = "client", name = "客户端管理模块")
@SecurityRequirement(name = HttpHeaders.AUTHORIZATION)
public class SysClientController {

	private final SysOauthClientDetailsService clientDetailsService;
	private final ClientConverter clientConverter;
	private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

	/**
	 * 通过ID查询
	 * @param clientId clientId
	 * @return SysOauthClientDetails
	 */
	@GetMapping("/{id}")
	public R getByClientId(@PathVariable("id") String id) {
		SysOauthClientDetails details = clientDetailsService
			.getOne(Wrappers.<SysOauthClientDetails>lambdaQuery().eq(SysOauthClientDetails::getId, id));
		return R.ok(details);
	}

	/**
	 * 简单分页查询
	 * @param page 分页对象
	 * @param sysOauthClientDetails 系统终端
	 * @return
	 */
	@GetMapping("/page")
	public R<IPage<SysOauthClientVO>> getOauthClientDetailsPage(@ParameterObject Page page,
			@ParameterObject SysOauthClientDTO sysOauthClientDetails) {
		LambdaQueryWrapper<SysOauthClientDetails> wrapper = Wrappers.<SysOauthClientDetails>lambdaQuery()
			.eq(StrUtil.isNotBlank(sysOauthClientDetails.getClientId()), SysOauthClientDetails::getClientId,
					sysOauthClientDetails.getClientId())
			.like(StrUtil.isNotBlank(sysOauthClientDetails.getClientName()), SysOauthClientDetails::getClientName,
					sysOauthClientDetails.getClientName())
			.eq(sysOauthClientDetails.getStatus() != null, SysOauthClientDetails::getStatus ,sysOauthClientDetails.getStatus());
			Page<SysOauthClientDetails> clientPage = clientDetailsService.page(page, wrapper);
			
			IPage<SysOauthClientVO> pageVO = clientPage.convert(client->{
				return clientConverter.toVo(client);
		});
		return R.ok(pageVO);
	}

	/**
	 * 添加
	 * @param clientDetails 实体
	 * @return success/false
	 */
	@SysLog("添加终端")
	@PostMapping
	@HasPermission("sys:client:add")
	public R add(@Validated(CreateGroup.class) @RequestBody SysOauthClientDTO clientDetails) {
		return R.ok(clientDetailsService.saveClient(clientConverter.toEntity(clientDetails)));
	}

	/**
	 * 删除
	 * @param ids ID 列表
	 * @return success/false
	 */
	@SysLog("删除终端")
	@DeleteMapping("/{id}")
	@HasPermission("sys:client:del")
	public R removeById(@PathVariable("id") Long id) {
		return R.ok(clientDetailsService.removeById(id));
	}

	/**
	 * 编辑
	 * @param clientDetails 实体
	 * @return success/false
	 */
	@SysLog("编辑终端")
	@PutMapping
	@HasPermission("sys:client:edit")
	public R update(@Validated(UpdateGroup.class) @RequestBody SysOauthClientDTO clientDetails) {
		return R.ok(clientDetailsService.updateClientById(clientConverter.toEntity(clientDetails)));
	}

	// @Inner
	// @RequireServiceAuth
	@GetMapping("/details")
	public R<ClientRegisteredDTO> getClientDetailsById(@RequestParam String clientId) {
		SysOauthClientDetails client = clientDetailsService.getOne(
				Wrappers.<SysOauthClientDetails>lambdaQuery().eq(SysOauthClientDetails::getClientId, clientId), false);
		if (client == null) {
			return R.failed("无效的clientId");
		}
		return R.ok(clientConverter.toClientRegisteredDTO(client));
	}

	/**
	 * 同步缓存字典
	 * @return R
	 */
	@SysLog("同步终端")
	@PutMapping("/sync")
	public R sync() {
		return clientDetailsService.syncClientCache();
	}

	// /**
	//  * 导出所有客户端
	//  * @return excel
	//  */
	// @ResponseExcel
	// @SysLog("导出excel")
	// @GetMapping("/export")
	// public List<SysOauthClientDetails> export(SysOauthClientDetails sysOauthClientDetails) {
	// 	return clientDetailsService.list(Wrappers.query(sysOauthClientDetails));
	// }

	// @GetMapping("/list")
	// public R listEnabled() {
	// 	return R.ok(clientDetailsService.list(Wrappers.<SysOauthClientDetails>lambdaQuery()
	// 		.eq(SysOauthClientDetails::getStatus, ClientStatusEnum.ENABLED)));
	// }

	@SysLog("启用/禁用客户端")
	@PutMapping("/toggle-status/{id}")
	@HasPermission("sys:client:edit")
	public R toggleStatus(@PathVariable("id") Long id) {
		SysOauthClientDetails details = clientDetailsService
			.getOne(Wrappers.<SysOauthClientDetails>lambdaQuery().eq(SysOauthClientDetails::getId, id));
		if (details == null) {
			return R.failed("客户端不存在");
		}
		details.setStatus(ClientStatusEnum.ENABLED.equals(details.getStatus()) ? ClientStatusEnum.DISABLED : ClientStatusEnum.ENABLED);
		return R.ok(clientDetailsService.updateById(details));
	}

	/**
	 * 内部服务，用于验证服务访问权限
	 * 目前只验证已授权服务，不验证具体资源
	 * @param callerServiceId
	 * @param providerServiceId
	 * @param requestPath
	 * @return
	 */
	@GetMapping("/serviceAuth/check")
	@HasPermission("upms:client:service_auth:check")
	public Boolean checkServiceAuth(@RequestParam("callerServiceId") String callerServiceId,
									@RequestParam("providerServiceId") String providerServiceId,
								    @RequestParam("requestPath") String requestPath,
									@RequestParam("method") String method) {
		SysOauthClientDetails client = clientDetailsService.getOne(Wrappers.<SysOauthClientDetails>lambdaQuery().eq(SysOauthClientDetails::getClientId, callerServiceId));
		if(client == null || (StringUtils.isEmpty(client.getAuthorities()))){
			return Boolean.FALSE;
		}
		String authorities = client.getAuthorities();
		if(StringUtils.isBlank(authorities)){
			return Boolean.FALSE;
		}
		List<String> roleCodes = StrUtil.splitTrim(authorities, ',');
		List<ApiRule> apiRules = clientDetailsService.loadApiRulesByAuthorities(roleCodes);
		if(CollectionUtil.isEmpty(apiRules)){
			return Boolean.FALSE;
		}
		return apiRules.stream()
            .filter(rule -> StrUtil.isNotBlank(rule.getPath()))
            .anyMatch(rule ->
                    (StrUtil.isBlank(rule.getProvider()) || providerServiceId.equals(rule.getProvider()))
                    && (StrUtil.isBlank(rule.getMethod()) || StrUtil.equalsIgnoreCase(rule.getMethod(), method))
                    && PATH_MATCHER.match(rule.getPath(), requestPath)
            );
	}
}
