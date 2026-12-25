package com.pig4cloud.pig.admin.controller;

import com.pig4cloud.pig.admin.mapper.SysRolePermissionMapper;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;


/**
 * 数据权限对外接口
 * 仅供内部服务调用，网关层应配置为内网白名单
 */
@RestController
@RequestMapping("/role-permission")
@RequiredArgsConstructor
public class SysRolePermissionController {

    private final SysRolePermissionMapper rolePermissionMapper;
    // private final PermissionService permissionService;

    // @GetMapping("/{roleId}/permissions")
    // public R<List<Long>> getGranted(@PathVariable Long roleId) {
    //     return R.ok(rolePermissionMapper.selectList(Wrappers.<SysRolePermission>lambdaQuery().eq(SysRolePermission::getRoleId, roleId))
    //         .stream().map(SysRolePermission::getPermissionId).toList());
    // }

    // @PostMapping("/{roleId}/permissions")
    // public R<Void> grant(@PathVariable Long roleId, @RequestBody List<Long> permissionIds) {
    //     permissionService.grantToRole(roleId, permissionIds); return R.ok();
    // }

}