package com.pig4cloud.pig.admin.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.vo.ResourceTreeVO;
import com.pig4cloud.pig.admin.mapper.SysPermissionMapper;
import com.pig4cloud.pig.admin.mapper.SysResourceMapper;
import com.pig4cloud.pig.admin.service.SysResourceService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SysResourceServiceImpl extends ServiceImpl<SysResourceMapper, SysResource> implements SysResourceService {
    private final SysResourceMapper resourceMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    public List<ResourceTreeVO> getMenuTree() {
        List<SysResource> list = resourceMapper.selectList(
                new LambdaQueryWrapper<SysResource>()
                        .in(SysResource::getResourceType, "MODULE", "MENU")
                        .orderByAsc(SysResource::getSortOrder)
        );
        return buildTree(list, 0L);
    }

    @Override
    public List<SysResource> listDataResources() {
        return resourceMapper.selectList(
                new LambdaQueryWrapper<SysResource>()
                        .eq(SysResource::getResourceType, "DATA")
                        .orderByAsc(SysResource::getSortOrder)
        );
    }

    private List<ResourceTreeVO> buildTree(List<SysResource> list, Long parentId) {
        return list.stream()
                .filter(r -> r.getParentId().equals(parentId))
                .map(r -> {
                    ResourceTreeVO vo = new ResourceTreeVO();
                    vo.setResourceId(r.getResourceId());
                    vo.setResourceName(r.getResourceName());
                    vo.setResourceType(r.getResourceType());
                    vo.setPath(r.getPath());
                    vo.setIcon(r.getIcon());
                    vo.setChildren(buildTree(list, r.getResourceId()));
                    return vo;
                }).collect(Collectors.toList());
    }
    

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteResourceAndPermissions(Long resourceId) {
        // 1. 查询该资源下绑定的所有权限点ID
        List<Long> permissionIds = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>().eq(SysPermission::getResourceId, resourceId)
        ).stream().map(SysPermission::getPermissionId).collect(Collectors.toList());

        // 2. 如果存在关联的权限点，进行级联删除
        if (!permissionIds.isEmpty()) {
            permissionMapper.deleteBatchIds(permissionIds);
            
            // 3. 清理缓存 (非常重要)
            permissionIds.forEach(pid -> {
                // redisTemplate.delete("sys:permission:" + pid);
            });
        }

        this.removeById(resourceId);
    }

}
