package com.pig4cloud.pig.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pig4cloud.pig.admin.api.dto.GrantDTO;
import com.pig4cloud.pig.admin.api.dto.SysPermissionDTO;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.vo.DataPermissionVO;
import com.pig4cloud.pig.admin.api.vo.PermissionTreeVO;
import com.pig4cloud.pig.admin.api.vo.PermissionVO;
import com.pig4cloud.pig.admin.convertor.PermissionConverter;
import com.pig4cloud.pig.admin.service.SysPermissionService;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.common.core.validation.group.CreateGroup;
import com.pig4cloud.pig.common.core.validation.group.UpdateGroup;
import com.pig4cloud.pig.common.log.annotation.SysLog;
import com.pig4cloud.pig.common.security.annotation.HasPermission;
import com.pig4cloud.pig.common.security.annotation.Inner;
import com.pig4cloud.pig.common.security.annotation.RequireServiceAuth;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@AllArgsConstructor
@RequestMapping("/permissions")
@Tag(description = "permission", name = "权限资源管理模块")
@SecurityRequirement(name = HttpHeaders.AUTHORIZATION)
public class SysPermissionController {

	private final SysPermissionService permissionService;
	private final PermissionConverter permissionConverter;

	/**
	 * 权限点 详情
	 * 
	 * @param 
	 * @return 
	 * @author Nick
	 * @date 2026-11-06
	 */	
	@GetMapping("/{id}")
	@HasPermission("upms:permission:detail")
	public R<PermissionVO> details(@PathVariable Long id) {
		return R.ok(permissionService.queryPermissionVOById(id));
	}


	/**
	 * 分页查询权限信息
	 * @param page 分页对象
	 * @param permissionDTO 查询条件
	 * @return 分页对象
	 */
	@GetMapping("/pages")
	@HasPermission("upms:permission:page")
	public R<IPage<PermissionVO>> pages(Page page, SysPermissionDTO permissionDTO) {		
		IPage<PermissionVO> pageVO = permissionService.selectPermissionVOPage(page, permissionDTO);
		return R.ok(pageVO);
	}
	/**
	 * 新增权限
	 * 
	 * @param 
	 * @return 
	 * @author Nick
	 * @date 2026-11-06
	 */	
	@SysLog("新增权限")
	@PostMapping
	@HasPermission("upms:permission:add")
	public R save(@Validated(CreateGroup.class) @RequestBody SysPermissionDTO sysPermission) {
		int susRec = permissionService.savePermission(permissionConverter.toEntity(sysPermission));
		return susRec > 0?R.ok() : R.failed();
	}
	/**
	 * 删除权限
	 * 
	 * @param 
	 * @return 
	 * @author Nick
	 * @date 2026-11-06
	 */	
	@SysLog("删除权限")
	@DeleteMapping("/{id}")
	@HasPermission("upms:permission:del")
	public R removeById(@PathVariable Long id) {
		return permissionService.removePermissionById(id);
	}

	/**
	 * 更新权限点
	 * 
	 * @param 
	 * @return 
	 * @author Nick
	 * @date 2026-11-08
	 */	
	@SysLog("更新权限点")
	@PutMapping
	@HasPermission("upms:permission:edit")
	public R update(@Validated(UpdateGroup.class) @RequestBody SysPermissionDTO sysPermission) {
		SysPermission permission = permissionConverter.toEntity(sysPermission);
		return R.ok(permissionService.updatePermissionById(permission));
	}

	@Inner
	@RequireServiceAuth
	@GetMapping("/authorize-rules")
	public R<List<SysPermissionDTO>> getAuthorizeRules() {
		return R.ok(permissionService.listAuthorizeRules());
	}

	@Inner
	@RequireServiceAuth
	@GetMapping("/check/{userId}/{permCode}")
	@HasPermission("upms:permission:check")
	public R checkPermission(@PathVariable("userId")Long userId, @PathVariable("permCode")String permCode) {
		return R.ok(permissionService.checkPermission(userId, permCode));
	}

	// @PostMapping("/batch-check")
	// public R batchCheckPermission(@RequestBody BatchCheckPermissionDTO dto) {
	// 	return R.ok(sysPermissionService.batchCheckPermission(dto.getUserId(), dto.getPermCodes()));
	// }

	/**
	 * 功能权限树（授权界面 Tab 1）
	 * 
	 * 
	 * @return 
	 * @author Nick
	 * @date 2026-11-08
	 */	
    @GetMapping("/func-tree")
    public R<List<PermissionTreeVO>> funcTree() {
        return R.ok(permissionService.getFuncPermissionTree());
    }
	/**
	 * 数据权限列表（授权界面 Tab 2）
	 * 
	 * @param 
	 * @return 
	 * @author Nick
	 * @date 2026-11-09
	 */	
    @GetMapping("/data-list")
    public R<List<DataPermissionVO>> dataList() {
        return R.ok(permissionService.listDataPermissions());
    }

    /** 
	 * 查询某角色已授权的权限 ID 
	 * 
	 * 客户端根据获取的权限点IP 去匹配已经加载的整棵树
	 * 
	 */
    @GetMapping("/role/{roleId}/granted")
    public R<List<Long>> granted(@PathVariable Long roleId) {
        return R.ok(permissionService.listGrantedIds(roleId));
    }

    /** 保存角色授权 */
    @PostMapping("/role/{roleId}/grant")
    public R grant(@PathVariable Long roleId, @RequestBody GrantDTO dto) {
        permissionService.grantToRole(roleId, dto.getPermissionIds());
        return R.ok();
    }

}