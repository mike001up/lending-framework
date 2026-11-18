package com.pig4cloud.pig.admin.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pig4cloud.pig.admin.api.dto.ActionDTO;
import com.pig4cloud.pig.admin.api.entity.SysAction;
import com.pig4cloud.pig.admin.service.SysActionService;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.common.core.validation.group.CreateGroup;
import com.pig4cloud.pig.common.core.validation.group.UpdateGroup;
import com.pig4cloud.pig.common.security.annotation.HasPermission;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;

/**
 * 后台管理 - 动作管理
 * 
 */
@RestController
@RequestMapping("/actions")
@RequiredArgsConstructor
public class SysActionController {
    private final SysActionService actionService;

    /**
     * 分页查询动作
     * 
     * @param page
     * @param actionName
     * @return
     * @author Nick
     * @date 2026-11-05
     */
	@GetMapping("/pages")
	@HasPermission("upms:action:page")
    public R<Page<SysAction>> page(Page page, ActionDTO actionName) {
        return R.ok(actionService.page(page,
                Wrappers.<SysAction>lambdaQuery()
                        .like(StrUtil.isNotBlank(actionName.getActionName()), SysAction::getActionName, actionName.getActionName())
        ));
    }

    /**
     * 根据ID查询动作
     * 
     * @param id 动作ID
     * @return
     */
    @GetMapping("/{id}")
    @HasPermission("upms:action:detail")
    public R<SysAction> getById(@PathVariable Long id) {
        return R.ok(actionService.getById(id));
    }

    /**
     * 新增动作
     * 
     * @param 
     * @return 
     * @author Nick
     * @date 2026-11-05
     */
    @PostMapping
    @HasPermission("upms:action:add")
    public R<Void> save(@Validated(CreateGroup.class) @RequestBody SysAction action) {
        actionService.save(action);
        return R.ok();
    }
    /**
     * 修改动作
     * 
     * @param 
     * @return 
     * @author Nick
     * @date 2026-11-05
     */
    @PutMapping("/{id}")
    @HasPermission("upms:action:edit")
    public R update(@PathVariable Long id, @Validated(UpdateGroup.class) @RequestBody SysAction action) {
        action.setActionId(id);
        actionService.updateById(action);
        return R.ok();
    }
    /**
     * 删除动作
     * 
     * @param 
     * @return 
     * @author Nick
     * @date 2026-11-05
     */    
    @DeleteMapping("/{id}")
    @HasPermission("upms:action:del")
    public R delete(@PathVariable Long id) {
        actionService.removeActionAndPerm(id);
        return R.ok();
    }
}
