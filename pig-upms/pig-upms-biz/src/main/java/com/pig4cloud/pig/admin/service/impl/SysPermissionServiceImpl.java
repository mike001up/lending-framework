package com.pig4cloud.pig.admin.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.tree.Tree;
import cn.hutool.core.lang.tree.TreeNode;
import cn.hutool.core.lang.tree.TreeUtil;
import cn.hutool.core.util.StrUtil;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pig4cloud.pig.admin.api.dto.PermissionDTO;
import com.pig4cloud.pig.admin.api.entity.SysAction;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.entity.SysRolePermission;
import com.pig4cloud.pig.admin.api.entity.SysUserRole;
import com.pig4cloud.pig.admin.api.vo.DataPermissionItemVO;
import com.pig4cloud.pig.admin.api.vo.DataPermissionVO;
import com.pig4cloud.pig.admin.api.vo.PermissionItemVO;
import com.pig4cloud.pig.admin.api.vo.PermissionTreeVO;
import com.pig4cloud.pig.admin.api.vo.PermissionVO;
import com.pig4cloud.pig.admin.api.vo.UserPermissionVO;
import com.pig4cloud.pig.admin.mapper.SysActionMapper;
import com.pig4cloud.pig.admin.mapper.SysPermissionMapper;
import com.pig4cloud.pig.admin.mapper.SysResourceMapper;
import com.pig4cloud.pig.admin.mapper.SysRolePermissionMapper;
import com.pig4cloud.pig.admin.mapper.SysUserRoleMapper;
import com.pig4cloud.pig.admin.service.SysPermissionService;
import com.pig4cloud.pig.common.core.constant.CacheConstants;
import com.pig4cloud.pig.common.core.constant.enums.DataScopeTypeEnum;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;
// import com.pig4cloud.pig.common.core.data.UserPermissionVO;
import com.pig4cloud.pig.common.core.exception.ErrorCodes;
import com.pig4cloud.pig.common.core.util.MsgUtils;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.common.mybatis.base.BaseServiceImpl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
@Slf4j
public class SysPermissionServiceImpl extends BaseServiceImpl<SysPermissionMapper, SysPermission> implements SysPermissionService {
	private final SysRolePermissionMapper rolePermissionMapper;
	private final SysUserRoleMapper sysUserRoleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysResourceMapper resourceMapper;
    private final SysActionMapper actionMapper;

    /**
     * 
     * 
     * @param 
     * @return 
     * @author Nick
     * @date 2026-11-07
     */    
	@Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConstants.PERMISSION_CACHE, allEntries = true)
	public Long savePermission(SysPermission sysPermission) {	
		return this.saveIfAbsent(sysPermission).getPermissionId();
	}

    /**
     * 查询指定所有角色的权限集合
     * 
     * 
     * 
     * @param 
     * @return 
     * @author Nick
     * @date 2026-11-19
     */    
	@Override
	public List<SysPermission> findPermissionByRoleIds(List<Long> roleId) {
		return baseMapper.listPermissionsByRoleIds(roleId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	@CacheEvict(value = CacheConstants.PERMISSION_CACHE, allEntries = true)
	public R removePermissionById(Long id) {
		return R.ok(this.removeById(id));
	}

	@Override
    @Transactional(rollbackFor = Exception.class)
	@CacheEvict(value = CacheConstants.PERMISSION_CACHE, allEntries = true)
	public Boolean updatePermissionById(SysPermission sysPermission) {
		return this.updateById(sysPermission);
	}

	// @Override
	// public List<TreeNode<Long>> treePermission(Long parentId, String name) {
	// 	return baseMapper.selectList(Wrappers.<SysPermission>lambdaQuery()
    //         // 传入父ID，就查该父节点下的所有子节点
    //         .eq(parentId != null, SysPermission::getParentId, parentId)
    //         // 没传父ID，就查所有根节点（parent_id 为 NULL）
    //         .isNull(parentId == null, SysPermission::getParentId)
    //         .like(StrUtil.isNotBlank(name), SysPermission::getPermName, name)
    //         .orderByAsc(SysPermission::getSortOrder))
    //     .stream()
    //     .map(this::toTreeNode)
    //     .collect(Collectors.toList());
	// }

	// private TreeNode<Long> toTreeNode(SysPermission perm) {
	// 	TreeNode<Long> node = new TreeNode<>();
	// 	node.setId(perm.getPermissionId());
	// 	node.setName(perm.getPermName());
	// 	node.setParentId(perm.getParentId());
	// 	node.setWeight(perm.getSortOrder());
	// 	Map<String, Object> extra = new HashMap<>();
	// 	extra.put("permission", perm.getPermission());
	// 	extra.put("permissionCode", perm.getPermCode());
	// 	extra.put("description", perm.getDescription());
	// 	extra.put("path", perm.getPath());
	// 	extra.put("method", perm.getMethod());
	// 	extra.put("sortOrder", perm.getSortOrder());
	// 	node.setExtra(extra);
	// 	return node;
	// }

	@Override
    @Cacheable(value = CacheConstants.PERMISSION_CACHE, 
        key = "'"+CacheConstants.PERMISSION_CACHE_ALL_PERMISSION +"'",
           unless = "#result == null || #result.isEmpty()",
           sync = true)
	public List<PermissionDTO> listAuthorizeRules() {
        return permissionMapper.listAuthorizeRules();
	}

	// @Override
	// public Boolean checkPermission(Long userId, String permCode) {
	// 	Long count = sysUserRoleMapper.countUserPermission(userId, permCode);
		
	// 	return count > 0;
	// }

	// @Override
	// public List<Boolean> batchCheckPermission(Long userId, List<String> permCodes) {
	// 	return permCodes.stream().map(code -> checkPermission(userId, code)).collect(Collectors.toList());
	// }

	@Override
    @Cacheable(value = CacheConstants.PERMISSION_CACHE, key = "'func_permission'",
           unless = "#result == null || #result.isEmpty()",
           sync = true)
    public List<PermissionTreeVO> getFuncPermissionTree() {
        // 查所有功能权限点，并填充资源名、动作名
        List<SysPermission> permissions = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .isNotNull(SysPermission::getButtonCodes) // 功能权限点的特征
        );

        // 按 resource_id 分组
        Map<Long, List<SysPermission>> byResource = permissions.stream()
                .collect(Collectors.groupingBy(SysPermission::getResourceId));

        // 查所有 MENU / MODULE 资源
        List<SysResource> resources = resourceMapper.selectList(
                new LambdaQueryWrapper<SysResource>()
                        .in(SysResource::getResourceType, "MODULE", "MENU")
                        .orderByAsc(SysResource::getSortOrder)
        );
        Map<Long, SysResource> resMap = resources.stream()
                .collect(Collectors.toMap(SysResource::getResourceId, r -> r));

        // 查所有动作
        Map<Long, String> actionMap = actionMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysAction::getActionId, SysAction::getActionName));

        // 组装树
        return buildPermissionTree(resources, 0L, byResource, actionMap);
    }

    private List<PermissionTreeVO> buildPermissionTree(
            List<SysResource> resources, Long parentId,
            Map<Long, List<SysPermission>> byResource,
            Map<Long, String> actionMap) {

        return resources.stream()
                .filter(r -> r.getParentId().equals(parentId))
                .map(r -> {
                    PermissionTreeVO vo = new PermissionTreeVO();
                    vo.setResourceId(r.getResourceId());
                    vo.setName(r.getResourceName());
                    vo.setResourceType(r.getResourceType());

                    // 挂上该资源的权限点（动作）
                    List<SysPermission> perms = byResource.getOrDefault(r.getResourceId(), Collections.emptyList());
                    vo.setPermissions(perms.stream().map(p -> {
                        PermissionItemVO item = new PermissionItemVO();
                        item.setPermissionId(p.getPermissionId());
                        item.setPermissionCode(p.getPermissionCode());
                        item.setActionName(actionMap.getOrDefault(p.getActionId(), "未知"));
                        return item;
                    }).collect(Collectors.toList()));

                    // 递归子节点
                    vo.setChildren(buildPermissionTree(resources, r.getResourceId(), byResource, actionMap));
                    return vo;
                }).collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = CacheConstants.PERMISSION_CACHE, key = "'data_permission'",
           unless = "#result == null || #result.isEmpty()",
           sync = true)
    public List<DataPermissionVO> listDataPermissions() {
        // 查所有 DATA 类型资源
        List<SysResource> dataResources = resourceMapper.selectList(
                new LambdaQueryWrapper<SysResource>()
                        .eq(SysResource::getResourceType, "DATA")
                        .orderByAsc(SysResource::getSortOrder)
        );

        // 查这些资源下的数据权限点
        List<Long> dataResIds = dataResources.stream().map(SysResource::getResourceId).toList();
        List<SysPermission> dataPerms = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .in(SysPermission::getResourceId, dataResIds)
                        .isNotNull(SysPermission::getDataScope)
        );

        Map<Long, String> actionMap = actionMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysAction::getActionId, SysAction::getActionName));

        Map<Long, List<SysPermission>> byRes = dataPerms.stream()
                .collect(Collectors.groupingBy(SysPermission::getResourceId));

        return dataResources.stream().map(r -> {
            DataPermissionVO vo = new DataPermissionVO();
            vo.setResourceId(r.getResourceId());
            vo.setResourceName(r.getResourceName());
            vo.setTableName(r.getPath());
            vo.setPermissions(byRes.getOrDefault(r.getResourceId(), Collections.emptyList())
                    .stream().map(p -> {
                        DataPermissionItemVO item = new DataPermissionItemVO();
                        item.setPermissionId(p.getPermissionId());
                        item.setPermissionCode(p.getPermissionCode());
                        item.setActionName(actionMap.getOrDefault(p.getActionId(), ""));
                        item.setDataScope(p.getDataScope());
                        return item;
                    }).collect(Collectors.toList()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = CacheConstants.PERMISSION_CACHE, key = "'role-perm-ids:' + #roleId", sync = true)
    public List<Long> listGrantedIds(Long roleId) {
        return rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, roleId)
        ).stream().map(SysRolePermission::getPermissionId).collect(Collectors.toList());
    }

    @Override
    @CacheEvict(value = CacheConstants.PERMISSION_CACHE, key = "'role-perm-ids:' + #roleId")
    @Transactional
    public void grantToRole(Long roleId, List<Long> permissionIds) {
        // 先删后插（简单粗暴，适合权限量不大的场景）
        rolePermissionMapper.deleteByRoleId(roleId);
        if (permissionIds != null && !permissionIds.isEmpty()) {
            rolePermissionMapper.batchInsert(roleId, permissionIds);
        }
    }

    @Override
    public UserPermissionVO loadUserPermissions(Long userId) {
        List<SysPermission> permissions = permissionMapper.listByUserId(userId);


        // 1. 按钮集合（前端 v-if 用）
        Set<String> buttons = permissions.stream()
                .filter(p -> p.getButtonCodes() != null)
                .flatMap(p -> p.getButtonCodes().stream())
                .collect(Collectors.toSet());

        // 2. 权限码集合（后端 @PreAuthorize 用）
        Set<String> codes = permissions.stream()
                .map(SysPermission::getPermissionCode)
                .collect(Collectors.toSet());

        
        // 3. 数据权限表名 → 范围配置
        Map<String, DataScopeConfig> dataScopes = new HashMap<>();
        for (SysPermission p : permissions) {
            if (p.getDataScope() != null) {
                SysResource res = resourceMapper.selectById(p.getResourceId());
                if (res != null && "DATA".equals(res.getResourceType())) {
                    // 相同表名，按优先级取最宽松（ALL > SELF_AND_CHILD > SELF > CUSTOM）
                    DataScopeConfig existing = dataScopes.get(res.getPath());
                    if (existing == null || priority(p.getDataScope()) > priority(existing)) {
                        dataScopes.put(res.getPath(), p.getDataScope());
                    }
                }
            }
        }
        UserPermissionVO vo = UserPermissionVO.builder().buttons(buttons).codes(codes).dataScopes(dataScopes).build();
        return vo;
    }

    private int priority(DataScopeConfig s) {
        return switch (s.getScopeType()) {
            case ALL -> 4;
            case SELF_AND_CHILD -> 3;
            case SELF -> 2;
            case CUSTOM -> 1;
            default -> 0;
        };
    }

    @Override
    public DataScopeConfig findDataScopeForTable(Long userId, String tableName) {
        UserPermissionVO vo = loadUserPermissions(userId);
        return vo.getDataScopes().get(tableName);
    }

    @Override
    public IPage<PermissionVO> selectPermissionVOPage(Page<?> page, PermissionDTO permissionDTO) {
        LambdaQueryWrapper<SysPermission> wrappers = Wrappers.<SysPermission>lambdaQuery()
			.like(StrUtil.isNotBlank(permissionDTO.getPermissionCode()), SysPermission::getPermissionCode, permissionDTO.getPermissionCode())
			.eq(permissionDTO.getResourceId() != null, SysPermission::getResourceId, permissionDTO.getResourceId())
			.eq(permissionDTO.getActionId() != null, SysPermission::getActionId, permissionDTO.getActionId());
        return permissionMapper.selectPermissionVOPage(page, wrappers);
    }
    @Override
    public PermissionVO queryPermissionVOById(Long id){
        return permissionMapper.queryPermissionVOById(id);
    }

    @Override
    protected LambdaQueryWrapper<SysPermission> buildUniqueKeyWrapper(SysPermission entity) {
        return new LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getPermissionCode, entity.getPermissionCode());
    }

}