package com.pig4cloud.pig.common.data.aspect;

import com.pig4cloud.pig.common.core.constant.enums.DataScopeTypeEnum;
import com.pig4cloud.pig.common.core.data.DataScopeConfig;
import com.pig4cloud.pig.common.core.data.DataScopeProvider;
import com.pig4cloud.pig.common.data.annotation.DataScope;
import com.pig4cloud.pig.common.data.context.DataScopeContext;
import com.pig4cloud.pig.common.security.service.PigUser;
import com.pig4cloud.pig.common.security.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Aspect
@RequiredArgsConstructor
public class DataScopeAspect {

    private final ObjectProvider<DataScopeProvider> providerProvider;

    /** 特殊字段：使用 userId 而非 username */
    private static final String USER_ID_COLUMN = "user_id";

    @Around("@annotation(dataScope)")
    public Object around(ProceedingJoinPoint pjp, DataScope dataScope) throws Throwable {
        PigUser user = SecurityUtils.getUser();
        if (user == null) {
            return pjp.proceed();
        }

        DataScopeProvider provider = providerProvider.getIfAvailable();
        if (provider == null) {
            return pjp.proceed();
        }

        String scopeSql = buildScopeSql(user, dataScope, provider);
        DataScopeContext.set(scopeSql);
        try {
            return pjp.proceed();
        } finally {
            DataScopeContext.clear();
        }
    }

    private String buildScopeSql(PigUser user, DataScope dataScope, DataScopeProvider provider) {
        DataScopeConfig config = provider.getScopeConfig(user.getId(), dataScope.tableName());
        if (config == null) {
            log.warn("用户 {} 对表 {} 无数据权限配置，拒绝访问",
                    user.getId(), dataScope.tableName());
            return "1=0";
        }

        String prefix = StringUtils.hasText(dataScope.tableAlias())
                ? dataScope.tableAlias() + "." : "";
        String ownerCol = StringUtils.hasText(dataScope.ownerColumn())
                ? dataScope.ownerColumn()
                : config.getOwnerColumn();

        if (!StringUtils.hasText(ownerCol)) {
            log.error("数据权限缺少 ownerColumn，userId={}, table={}",
                    user.getId(), dataScope.tableName());
            return "1=0";
        }

        return switch (config.getScopeType()) {
            case ALL -> "1=1";

            case SELF -> {
                // 根据 owner_column 决定取 userId 还是 username
                String value = USER_ID_COLUMN.equals(ownerCol)
                        ? String.valueOf(user.getId())
                        : user.getUsername();
                yield prefix + ownerCol + " = " + wrap(value);
            }

            case SELF_AND_CHILD -> {
                String hierarchyType = StringUtils.hasText(config.getHierarchyType())
                        ? config.getHierarchyType() : "org";
                List<String> values = provider.listOwnerValues(
                        user.getId(), hierarchyType, ownerCol);
                if (CollectionUtils.isEmpty(values)) {
                    String selfValue = USER_ID_COLUMN.equals(ownerCol)
                            ? String.valueOf(user.getId())
                            : user.getUsername();
                    yield prefix + ownerCol + " = " + wrap(selfValue);
                }
                yield prefix + ownerCol + " IN ("
                        + values.stream().map(this::wrap).collect(Collectors.joining(","))
                        + ")";
            }

            case CUSTOM -> StringUtils.hasText(config.getCustomSql())
                    ? config.getCustomSql() : "1=0";

            default -> {
                log.warn("未知的数据范围类型: {}", config.getScopeType());
                yield "1=0";
            }
        };
    }

    /**
     * 值包装：统一加单引号，防 SQL 注入（转义单引号）
     * MySQL 对 create_by = '123' 会隐式转数字，不影响 user_id 匹配
     */
    private String wrap(String value) {
        if (value == null) {
            return "''";
        }
        return "'" + value.replace("'", "''") + "'";
    }
}