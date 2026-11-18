package com.pig4cloud.pig.admin.service.impl;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pig4cloud.pig.admin.api.entity.SysAction;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.vo.ResourceTreeVO;
import com.pig4cloud.pig.admin.mapper.SysActionMapper;
import com.pig4cloud.pig.admin.mapper.SysPermissionMapper;
import com.pig4cloud.pig.admin.mapper.SysResourceMapper;
import com.pig4cloud.pig.admin.service.SysActionService;
import com.pig4cloud.pig.admin.service.SysResourceService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SysActionServiceImpl extends ServiceImpl<SysActionMapper, SysAction> implements SysActionService {
    private final SysActionMapper resourceMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeActionAndPerm(Long actionId) {
        // 1. 查询该资源下绑定的所有权限点ID
        List<Long> permissionIds = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>().eq(SysPermission::getActionId, actionId)
        ).stream().map(SysPermission::getPermissionId).collect(Collectors.toList());

        // 2. 如果存在关联的权限点，进行级联删除
        if (!permissionIds.isEmpty()) {
            permissionMapper.deleteBatchIds(permissionIds);
            
            // 3. 清理缓存 (非常重要)
            permissionIds.forEach(pid -> {
                // redisTemplate.delete("sys:permission:" + pid);
            });
        }

        this.removeById(actionId);
    }
}
