package com.pig4cloud.pig.admin.service;

import java.util.List;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.vo.ResourceTreeVO;

public interface SysResourceService extends IService<SysResource> {
    /** 查询功能资源树（MODULE + MENU） */
    List<ResourceTreeVO> getMenuTree();

    /** 查询数据资源列表（DATA） */
    List<SysResource> listDataResources();

    void deleteResourceAndPermissions(Long id);
}
