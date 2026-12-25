package com.pig4cloud.pig.admin.service;

import cn.hutool.core.lang.tree.TreeNode;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.pig4cloud.pig.admin.api.dto.PermissionDTO;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.vo.DataPermissionVO;
import com.pig4cloud.pig.admin.api.vo.PermissionTreeVO;
import com.pig4cloud.pig.admin.api.vo.PermissionVO;
import com.pig4cloud.pig.admin.api.vo.UserPermissionVO;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.common.mybatis.base.IBaseService;

import java.util.List;

public interface SysPermissionService extends IBaseService<SysPermission> {

	Long savePermission(SysPermission sysPermission);

	List<SysPermission> findPermissionByRoleIds(List<Long> roleIds);

	R removePermissionById(Long id);

	Boolean updatePermissionById(SysPermission sysPermission);

	// List<TreeNode<Long>> treePermission(Long parentId, String name);

	List<PermissionDTO> listAuthorizeRules();

	// Boolean checkPermission(Long userId, String permCode);

	// List<Boolean> batchCheckPermission(Long userId, List<String> permCodes);

	/** 功能权限授权树：按菜单+动作聚合成权限点 */
    List<PermissionTreeVO> getFuncPermissionTree();

    /** 数据权限列表：DATA 资源 + 数据范围动作 */
    List<DataPermissionVO> listDataPermissions();

    /** 查询某角色已授权的权限 ID */
    List<Long> listGrantedIds(Long roleId);

    /** 保存角色授权 */
    void grantToRole(Long roleId, List<Long> permissionIds);

    /** 加载用户全部权限（登录时调用） */
    UserPermissionVO loadUserPermissions(Long userId);

    /** 数据权限查询：返回某用户对某表的 scope 配置 */
    DataScopeConfig findDataScopeForTable(Long userId, String tableName);

    IPage<PermissionVO> selectPermissionVOPage(Page<?> page, PermissionDTO permissionDTO);

    PermissionVO queryPermissionVOById(Long id);

}