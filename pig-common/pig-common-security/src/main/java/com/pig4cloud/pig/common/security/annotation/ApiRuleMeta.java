package com.pig4cloud.pig.common.security.annotation;

import java.lang.annotation.*;

@Target(ElementType.ANNOTATION_TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ApiRuleMeta {

    /** 被调服务名，用户权限场景可空 */
    String provider() default "";

    /** 接口路径，支持 AntPathMatcher 通配 */
    String path();

    /** HTTP method，空表示不限 */
    String method() default "";

    /** 接口规则映射的权限点标识，对应 ApiRule.permissionCode；空表示沿用父 sys_permission.permission_code */
    String permissionCode() default "";
}
