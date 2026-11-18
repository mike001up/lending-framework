package com.pig4cloud.pig.admin.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pig4cloud.pig.admin.api.dto.SysResourceDTO;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;
import com.pig4cloud.pig.admin.api.vo.ResourceTreeVO;
import com.pig4cloud.pig.admin.api.vo.ResourceVO;
import com.pig4cloud.pig.admin.convertor.ResourceConverter;
import com.pig4cloud.pig.admin.service.SysResourceService;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.common.core.validation.group.CreateGroup;
import com.pig4cloud.pig.common.core.validation.group.UpdateGroup;
import com.pig4cloud.pig.common.security.annotation.HasPermission;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/resources")
@RequiredArgsConstructor
public class SysResourceController {
    private final SysResourceService resourceService;
    private final ResourceConverter resourceConverter;

    /** 功能资源树（给 Tab 1 用） */
    @GetMapping("/menu-tree")
    public R<List<ResourceTreeVO>> menuTree() {
        return R.ok(resourceService.getMenuTree());
    }

    /** 数据资源列表（给 Tab 2 用） */
    @GetMapping("/data-list")
    public R<List<SysResource>> listDataResources() {
        return R.ok(resourceService.listDataResources());
    }
    
    /**
	 * 分页查询
	 * @param page 分页对象
	 * @param role 查询条件
	 * @return 分页对象
	 */
	@GetMapping("/pages")
	@HasPermission("upms:resource:page")
	public R<IPage<ResourceVO>> getPage(Page page, SysResourceDTO resourceDTO) {
		Page<SysResource> pages = resourceService.page(page, Wrappers.<SysResource>lambdaQuery()
			.like(StrUtil.isNotBlank(resourceDTO.getResourceName()), SysResource::getResourceName, resourceDTO.getResourceName())
			.eq(resourceDTO.getResourceType() != null, SysResource::getResourceType, resourceDTO.getResourceType())
            .eq(resourceDTO.getParentId() != null, SysResource::getParentId, resourceDTO.getParentId())
            .eq(StrUtil.isNotBlank(resourceDTO.getPath()), SysResource::getPath, resourceDTO.getPath())
		);
		IPage<ResourceVO> pageVO = pages.convert(resource->{
			return resourceConverter.toVo(resource);
		});
		return R.ok(pageVO);
	}

    /**
     * 用于查询资源详情
     * 
     * @param id 资源ID
     * @return 资源详情信息
     */
    @GetMapping("/{id}")
    public R<SysResource> getById(@PathVariable Long id) {
        return R.ok(resourceService.getById(id));
    }

    /**
     * 新增资源
     * @param resource
     * @return
     */
    @HasPermission("upms:resource:add")
    @PostMapping
    public R save(@Validated(CreateGroup.class) @RequestBody SysResourceDTO resource) {
        if (ResourceTypeEnum.DATA.equals(resource.getResourceType())) {
            resource.setParentId(null);
        }
        Long count = resourceService.count(Wrappers.<SysResource>lambdaQuery().eq(SysResource::getResourceName, resource.getResourceName()));
        if(count > 0){
            return R.failed("资源名称已存在");
        }
        resourceService.save(resourceConverter.toEntity(resource));
        return R.ok();
    }

    /**
     * 修改资源
     * @param id
     * @param resource
     * @return
     */
    @PutMapping("/{id}")
    @HasPermission("upms:resource:edit")
    public R update(@PathVariable Long id, @Validated(UpdateGroup.class) @RequestBody SysResourceDTO resource) {
        resource.setResourceId(id);
        resource.setResourceName(null);
        resourceService.updateById(resourceConverter.toEntity(resource));
        return R.ok();
    }
    /**
     * 删除资源
     * 级联删除 权限和权限授权
     * @param id
     * @return
     */
    @DeleteMapping("/{id}")
    @HasPermission("upms:resource:del")
    public R delete(@PathVariable Long id) {
        resourceService.deleteResourceAndPermissions(id);
        return R.ok();
    }
}
