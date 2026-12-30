package com.pig4cloud.pig.common.security.annotation;

import java.lang.annotation.*;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface PermissionMeta {

    /** 资源名，对应 sys_resource.resource_name */
    String resource();
    /** 资源代码，对应 sys_resource.resource_code */
    String resourceCode();

    /** 资源类型：MENU / DATA（MODULE 不允许程序注册，传入也忽略） */
    String resourceType() default "MENU";

    /** 父资源名（MODULE），后台已存在，MENU 必填 */
    String parent() default "";

    /** MENU 前端路由，对应 sys_resource.path */
    String resourcePath() default "";

    /** 资源图标，对应 sys_resource.icon */
    String icon() default "";

    /** 资源排序，对应 sys_resource.sort_order */
    int sortOrder() default 0;

    /** 动作标识，对应 sys_action.action_key。为空则只注册资源不注册权限点 */
    String action() default "";

    /** 动作名称，对应 sys_action.action_name。为空则用 action 兜底 */
    String actionName() default "";

    /** 权限点标识，对应 sys_permission.permission_code。为空则只注册资源不注册权限点 */
    String permissionCode() default "";

    /** 前端按钮标识，对应 sys_permission.button_codes */
    String[] buttonCodes() default {};

    /** 后端接口配置，对应 sys_permission.api_configs */
    ApiRuleMeta[] apiRules() default {};

    /** 数据范围配置，对应 sys_permission.data_scope，JSON 字符串 */
    String dataScope() default "";
}