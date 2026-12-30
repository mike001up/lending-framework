package com.pig4cloud.pig.admin.runner;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pig4cloud.pig.admin.api.dto.ApiRule;
import com.pig4cloud.pig.admin.api.entity.SysAction;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.enums.ResourceTypeEnum;
import com.pig4cloud.pig.admin.mapper.SysActionMapper;
import com.pig4cloud.pig.admin.mapper.SysPermissionMapper;
import com.pig4cloud.pig.admin.mapper.SysResourceMapper;
import com.pig4cloud.pig.common.core.constant.enums.IsDelEnum;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;
import com.pig4cloud.pig.common.security.annotation.ApiRuleMeta;
import com.pig4cloud.pig.common.security.annotation.PermissionMeta;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "pigx.permission-meta.register.enabled", havingValue = "true", matchIfMissing = true)
public class PermissionMetaRegistrar implements ApplicationRunner {

    private final ApplicationContext applicationContext;
    private final SysResourceMapper resourceMapper;
    private final SysActionMapper actionMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    public void run(ApplicationArguments args) {
        long start = System.currentTimeMillis();
        List<PermissionMeta> metas = scanMetas();
        if (CollUtil.isEmpty(metas)) {
            log.info("未扫描到 PermissionMeta 注解");
            return;
        }
        log.info("扫描到 {} 条 PermissionMeta 元数据", metas.size());

        List<SysResource> allResources = resourceMapper.selectList(
                Wrappers.<SysResource>lambdaQuery().eq(SysResource::getIsDel, IsDelEnum.NO));
        Map<String, SysResource> resourceByCode = allResources.stream()
                .filter(r -> StrUtil.isNotBlank(r.getResourceCode()))
                .collect(Collectors.toMap(SysResource::getResourceCode, r -> r, (a, b) -> a, LinkedHashMap::new));

        List<SysAction> allActions = actionMapper.selectList(
                Wrappers.<SysAction>lambdaQuery());
        Map<String, SysAction> actionByKey = allActions.stream()
                .collect(Collectors.toMap(SysAction::getActionKey, a -> a, (a, b) -> a, LinkedHashMap::new));

        List<SysPermission> allPermissions = permissionMapper.selectList(
                Wrappers.<SysPermission>lambdaQuery().eq(SysPermission::getIsDel, IsDelEnum.NO));
        Map<String, SysPermission> permissionByCode = allPermissions.stream()
                .collect(Collectors.toMap(SysPermission::getPermissionCode, p -> p, (a, b) -> a, LinkedHashMap::new));

        registerMenus(metas, resourceByCode);
        registerActions(metas, actionByKey);
        registerPermissions(metas, resourceByCode, actionByKey, permissionByCode);
        validateApiRulePermissionCodes(metas, permissionByCode);

        log.info("PermissionMeta 注册完成，耗时 {} ms", System.currentTimeMillis() - start);
    }

    private List<PermissionMeta> scanMetas() {
        Map<String, Object> controllers = applicationContext.getBeansWithAnnotation(RestController.class);
        List<PermissionMeta> metas = new ArrayList<>();
        for (Object bean : controllers.values()) {
            Class<?> clazz = AopUtils.getTargetClass(bean);
            PermissionMeta classMeta = clazz.getAnnotation(PermissionMeta.class);
            if (classMeta != null) {
                metas.add(classMeta);
            }
            for (Method method : clazz.getDeclaredMethods()) {
                PermissionMeta methodMeta = method.getAnnotation(PermissionMeta.class);
                if (methodMeta != null) {
                    metas.add(methodMeta);
                }
            }
        }
        return metas;
    }

    // ---------- 资源注册：MENU / DATA ----------

    private void registerMenus(List<PermissionMeta> metas,
            Map<String, SysResource> resourceByCode) {
        Map<String, PermissionMeta> byCode = new LinkedHashMap<>();
        for (PermissionMeta meta : metas) {
            if (StrUtil.isBlank(meta.resourceCode()) || StrUtil.isBlank(meta.resourceType())) {
                continue;
            }
            byCode.putIfAbsent(meta.resourceCode(), meta);
        }
        for (Map.Entry<String, PermissionMeta> e : byCode.entrySet()) {
            String resourceCode = e.getKey();
            PermissionMeta meta = e.getValue();
            String type = meta.resourceType();
            if (ResourceTypeEnum.MODULE.name().equals(type)) {
                log.warn("程序不注册 MODULE 资源，忽略: {}", resourceCode);
                continue;
            }
            if (ResourceTypeEnum.DATA.name().equals(type)) {
                upsertResource(meta, ResourceTypeEnum.DATA, 0L, resourceByCode);
                continue;
            }
            Long parentId = resolveParentModule(meta.parent(), resourceCode, resourceByCode);
            if (parentId == null) {
                continue;
            }
            upsertResource(meta, ResourceTypeEnum.MENU, parentId, resourceByCode);
        }
    }

    private Long resolveParentModule(String parentCode, String resourceCode,
            Map<String, SysResource> resourceByCode) {
        if (StrUtil.isBlank(parentCode)) {
            log.error("MENU '{}' 缺少 parent（必须是后台已存在的 MODULE 的 resource_code），跳过", resourceCode);
            return null;
        }
        SysResource parent = resourceByCode.get(parentCode);
        if (parent == null) {
            log.error("MENU '{}' 的父资源 code='{}' 不存在（MODULE 需人工在后台创建），跳过", resourceCode, parentCode);
            return null;
        }
        if (!ResourceTypeEnum.MODULE.equals(parent.getResourceType())) {
            log.error("MENU '{}' 的父资源 code='{}' 类型是 {}，不是 MODULE，跳过",
                    resourceCode, parentCode, parent.getResourceType());
            return null;
        }
        return parent.getResourceId();
    }

    private void upsertResource(PermissionMeta meta, ResourceTypeEnum type, Long parentId,
            Map<String, SysResource> resourceByCode) {
        String code = meta.resourceCode();
        SysResource existing = resourceByCode.get(code);
        if (existing == null) {
            SysResource resource = new SysResource();
            resource.setResourceCode(code);
            resource.setResourceName(meta.resource());
            resource.setResourceType(type);
            resource.setParentId(parentId);
            resource.setPath(StrUtil.isNotBlank(meta.resourcePath()) ? meta.resourcePath() : null);
            resource.setIcon(StrUtil.isNotBlank(meta.icon()) ? meta.icon() : null);
            resource.setSortOrder(meta.sortOrder());
            resource.setCreateBy("system");
            resource.setIsDel(IsDelEnum.NO);
            resourceMapper.insert(resource);
            resourceByCode.put(code, resource);
            log.info("注册 {}: code={}, name={}", type, code, meta.resource());
            return;
        }
        if (ResourceTypeEnum.MODULE.equals(existing.getResourceType())) {
            log.warn("资源 '{}' 已是 MODULE，程序不覆盖", code);
            return;
        }
        boolean changed = false;
        if (StrUtil.isNotBlank(meta.resource()) && !StrUtil.equals(existing.getResourceName(), meta.resource())) {
            existing.setResourceName(meta.resource());
            changed = true;
        }
        if (!Objects.equals(existing.getParentId(), parentId)) {
            existing.setParentId(parentId);
            changed = true;
        }
        if (StrUtil.isNotBlank(meta.resourcePath()) && !StrUtil.equals(existing.getPath(), meta.resourcePath())) {
            existing.setPath(meta.resourcePath());
            changed = true;
        }
        if (StrUtil.isNotBlank(meta.icon()) && !StrUtil.equals(existing.getIcon(), meta.icon())) {
            existing.setIcon(meta.icon());
            changed = true;
        }
        if (existing.getSortOrder() == null || existing.getSortOrder() != meta.sortOrder()) {
            existing.setSortOrder(meta.sortOrder());
            changed = true;
        }
        if (changed) {
            existing.setUpdateBy("system");
            existing.setUpdateTime(Instant.now());
            resourceMapper.updateById(existing);
            log.info("更新 {}: code={}", type, code);
        }
    }

    // ---------- 动作注册 ----------

    private void registerActions(List<PermissionMeta> metas, Map<String, SysAction> actionByKey) {
        Map<String, PermissionMeta> byKey = new LinkedHashMap<>();
        for (PermissionMeta meta : metas) {
            if (StrUtil.isNotBlank(meta.action())) {
                byKey.putIfAbsent(meta.action(), meta);
            }
        }
        for (Map.Entry<String, PermissionMeta> e : byKey.entrySet()) {
            String actionKey = e.getKey();
            PermissionMeta meta = e.getValue();
            if (actionByKey.containsKey(actionKey)) {
                continue;
            }
            SysAction action = new SysAction();
            action.setActionKey(actionKey);
            action.setActionName(StrUtil.isNotBlank(meta.actionName()) ? meta.actionName() : actionKey);
            actionMapper.insert(action);
            actionByKey.put(actionKey, action);
            log.info("注册动作: {}", actionKey);
        }
    }

    // ---------- 权限点注册 ----------

    private void registerPermissions(List<PermissionMeta> metas,
            Map<String, SysResource> resourceByCode,
            Map<String, SysAction> actionByKey,
            Map<String, SysPermission> permissionByCode) {
        Map<String, PermissionMeta> byCode = new LinkedHashMap<>();
        for (PermissionMeta meta : metas) {
            if (StrUtil.isNotBlank(meta.permissionCode())) {
                byCode.putIfAbsent(meta.permissionCode(), meta);
            }
        }
        for (Map.Entry<String, PermissionMeta> e : byCode.entrySet()) {
            String permissionCode = e.getKey();
            PermissionMeta meta = e.getValue();

            SysResource resource = resourceByCode.get(meta.resourceCode());
            if (resource == null) {
                log.error("权限点 {} 的资源 '{}'（code={}）不存在，跳过",
                        permissionCode, meta.resource(), meta.resourceCode());
                continue;
            }
            SysAction action = actionByKey.get(meta.action());
            if (action == null) {
                log.error("权限点 {} 的动作 '{}' 不存在，跳过", permissionCode, meta.action());
                continue;
            }

            List<ApiRule> apiConfigs = toApiConfigs(meta, permissionCode);
            List<String> buttonCodes = toButtonCodes(meta);
            DataScopeConfig dataScope = toDataScope(meta);

            SysPermission existing = permissionByCode.get(permissionCode);

            if (existing == null) {
                Long conflict = permissionMapper.selectCount(
                        Wrappers.<SysPermission>lambdaQuery()
                                .eq(SysPermission::getResourceId, resource.getResourceId())
                                .eq(SysPermission::getActionId, action.getActionId())
                                .eq(SysPermission::getIsDel, IsDelEnum.NO));
                if (conflict > 0) {
                    log.error("权限点 {} 的 resource+action 已被占用，跳过: resource={}, action={}",
                            permissionCode, meta.resourceCode(), meta.action());
                    continue;
                }
                SysPermission permission = new SysPermission();
                permission.setResourceId(resource.getResourceId());
                permission.setActionId(action.getActionId());
                permission.setPermissionCode(permissionCode);
                permission.setButtonCodes(buttonCodes);
                permission.setApiConfigs(apiConfigs);
                permission.setDataScope(dataScope);
                permission.setCreateBy("system");
                permission.setIsDel(IsDelEnum.NO);
                permissionMapper.insert(permission);
                permissionByCode.put(permissionCode, permission);
                log.info("注册权限点: {}", permissionCode);
            } else {
                boolean changed = false;
                if (!Objects.equals(existing.getApiConfigs(), apiConfigs)) {
                    existing.setApiConfigs(apiConfigs);
                    changed = true;
                }
                if (!Objects.equals(existing.getButtonCodes(), buttonCodes)) {
                    existing.setButtonCodes(buttonCodes);
                    changed = true;
                }
                if (!Objects.equals(existing.getDataScope(), dataScope)) {
                    existing.setDataScope(dataScope);
                    changed = true;
                }
                if (changed) {
                    existing.setUpdateBy("system");
                    existing.setUpdateTime(Instant.now());
                    permissionMapper.updateById(existing);
                    log.info("更新权限点: {}", permissionCode);
                }
            }
        }
    }

    private List<ApiRule> toApiConfigs(PermissionMeta meta, String parentPermissionCode) {
        if (meta.apiRules() == null || meta.apiRules().length == 0) {
            return null;
        }
        List<ApiRule> list = new ArrayList<>();
        for (ApiRuleMeta rule : meta.apiRules()) {
            ApiRule apiRule = new ApiRule();
            if (StrUtil.isNotBlank(rule.provider())) {
                apiRule.setProvider(rule.provider());
            }
            apiRule.setPath(rule.path());
            if (StrUtil.isNotBlank(rule.method())) {
                apiRule.setMethod(rule.method());
            }
            String rulePermissionCode = StrUtil.isNotBlank(rule.permissionCode())
                    ? rule.permissionCode()
                    : parentPermissionCode;
            if (StrUtil.isNotBlank(rulePermissionCode)) {
                apiRule.setPermissionCode(rulePermissionCode);
            }
            list.add(apiRule);
        }
        return list;
    }

    private List<String> toButtonCodes(PermissionMeta meta) {
        if (meta.buttonCodes() == null || meta.buttonCodes().length == 0) {
            return null;
        }
        return Arrays.asList(meta.buttonCodes());
    }

    private DataScopeConfig toDataScope(PermissionMeta meta) {
        if (StrUtil.isBlank(meta.dataScope())) {
            return null;
        }
        try {
            return JSONUtil.toBean(meta.dataScope(), DataScopeConfig.class);
        } catch (Exception e) {
            log.error("解析 dataScope JSON 失败: {}", meta.dataScope(), e);
            return null;
        }
    }

    // ---------- ApiRule.permissionCode 一致性校验 ----------

    private void validateApiRulePermissionCodes(List<PermissionMeta> metas,
            Map<String, SysPermission> permissionByCode) {
        Set<String> apiRulePermissionCodes = new LinkedHashSet<>();
        for (PermissionMeta meta : metas) {
            if (meta.apiRules() == null) {
                continue;
            }
            for (ApiRuleMeta rule : meta.apiRules()) {
                if (StrUtil.isNotBlank(rule.permissionCode())) {
                    apiRulePermissionCodes.add(rule.permissionCode());
                }
            }
        }
        for (String code : apiRulePermissionCodes) {
            if (!permissionByCode.containsKey(code)) {
                log.warn("ApiRule.permissionCode '{}' 未在 sys_permission 中注册，请确认注解是否遗漏对应权限点", code);
            }
        }
    }
}