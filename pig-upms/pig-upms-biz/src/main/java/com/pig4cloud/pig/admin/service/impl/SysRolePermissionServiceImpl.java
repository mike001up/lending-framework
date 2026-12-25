package com.pig4cloud.pig.admin.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.entity.SysRolePermission;
import com.pig4cloud.pig.admin.api.vo.UserPermissionVO;
import com.pig4cloud.pig.admin.mapper.SysPermissionMapper;
import com.pig4cloud.pig.admin.mapper.SysResourceMapper;
import com.pig4cloud.pig.admin.mapper.SysRolePermissionMapper;
import com.pig4cloud.pig.admin.service.SysRolePermissionService;
import com.pig4cloud.pig.common.core.constant.CacheConstants;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;

import lombok.AllArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class SysRolePermissionServiceImpl extends ServiceImpl<SysRolePermissionMapper, SysRolePermission> implements SysRolePermissionService {

	private final CacheManager cacheManager;
	private final SysPermissionMapper permissionMapper;
	private final SysResourceMapper resourceMapper;


	@Override
	@Transactional(rollbackFor = Exception.class)
	@CacheEvict(value = CacheConstants.PERMISSION_CACHE, key = "#roleId")
	public Boolean saveRolePermissions(Long roleId, List<String> permissionIds) {
		this.remove(Wrappers.<SysRolePermission>query().lambda().eq(SysRolePermission::getRoleId, roleId));

		if (CollectionUtil.isEmpty(permissionIds)) {
			return Boolean.TRUE;
		}
		List<SysRolePermission> rolePermissionList = permissionIds.stream().map(permId -> {
			return SysRolePermission.builder().roleId(roleId).permissionId(Long.valueOf(permId)).build();
		}).collect(Collectors.toList());

		cacheManager.getCache(CacheConstants.USER_DETAILS).clear();
		this.saveBatch(rolePermissionList);
		return Boolean.TRUE;
	}

	@Override
	public List<SysPermission> selectGrantPermission(Long userId) {
		return this.baseMapper.selectGrantPermission(userId);
	}

	// 加载用户权限 (供登录和拦截器调用)
	// @Override
    public UserPermissionVO loadUserPermissions(Long userId) {
        List<SysPermission> permissions = permissionMapper.listByUserId(userId);
        UserPermissionVO vo = new UserPermissionVO();

        // 1. 按钮集合
        Set<String> buttons = permissions.stream()
                .filter(p -> p.getButtonCodes() != null)
                .flatMap(p -> p.getButtonCodes().stream())
                .collect(Collectors.toSet());
        vo.setButtons(buttons);

        // 2. 权限码集合
        Set<String> codes = permissions.stream().map(SysPermission::getPermissionCode).collect(Collectors.toSet());
        vo.setCodes(codes);

        // 3. 数据权限配置 (按表名合并，优先级：ALL > SELF_AND_CHILD > SELF)
        Map<String, DataScopeConfig> dataScopes = new HashMap<>();
        for (SysPermission p : permissions) {
            if (p.getDataScope() != null) {
                SysResource res = resourceMapper.selectById(p.getResourceId());
                if (res != null && "DATA".equals(res.getResourceType())) {
                    DataScopeConfig existing = dataScopes.get(res.getPath());
                    if (existing == null || getPriority(p.getDataScope()) > getPriority(existing)) {
                        dataScopes.put(res.getPath(), p.getDataScope());
                    }
                }
            }
        }
        vo.setDataScopes(dataScopes);
        return vo;
    }

    private int getPriority(DataScopeConfig s) {
        return switch (s.getScopeType()) {
            case ALL -> 4; 
            case SELF_AND_CHILD -> 3; 
            case SELF -> 2; 
            case CUSTOM -> 1; 
            default -> 0;
        };
    }

}