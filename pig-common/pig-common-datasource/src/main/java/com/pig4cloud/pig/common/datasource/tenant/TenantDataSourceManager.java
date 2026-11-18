package com.pig4cloud.pig.common.datasource.tenant;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class TenantDataSourceManager {

    private final TenantDataSourceConfigProvider configProvider;

    /**
     * LRU 缓存：最多保留 MAX_ACTIVE_TENANTS 个活跃租户的连接池。
     * 超出时淘汰最久未使用的，关闭其连接池，释放连接。
     */
    private static final int MAX_ACTIVE_TENANTS = 50;

    private final Map<Long, DataSource> dataSourceCache =
            Collections.synchronizedMap(new LinkedHashMap<Long, DataSource>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, DataSource> eldest) {
                    if (size() > MAX_ACTIVE_TENANTS) {
                        closeQuietly(eldest.getValue());
                        log.info("LRU 淘汰租户数据源, tenantId={}", eldest.getKey());
                        return true;
                    }
                    return false;
                }
            });

    public DataSource getDataSource(Long tenantId) {
        return dataSourceCache.computeIfAbsent(tenantId, this::createDataSource);
    }

    private DataSource createDataSource(Long tenantId) {
        log.info("为租户创建数据源, tenantId={}", tenantId);
        TenantDataSourceConfig cfg = configProvider.getConfig(tenantId);
        if (cfg == null) {
            throw new IllegalStateException("租户数据源配置不存在, tenantId=" + tenantId);
        }
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(cfg.getUrl());
        hikari.setUsername(cfg.getUsername());
        hikari.setPassword(cfg.getPassword());
        hikari.setDriverClassName(cfg.getDriverClassName());
        // 关键：租户级连接池必须很小
        hikari.setMaximumPoolSize(cfg.getMaximumPoolSize() > 0 ? cfg.getMaximumPoolSize() : 3);
        hikari.setMinimumIdle(cfg.getMinimumIdle() > 0 ? cfg.getMinimumIdle() : 1);
        hikari.setConnectionTimeout(cfg.getConnectionTimeout() > 0 ? cfg.getConnectionTimeout() : 5000);
        hikari.setPoolName("tenant-" + tenantId);
        return new HikariDataSource(hikari);
    }

    private static void closeQuietly(DataSource ds) {
        if (ds instanceof AutoCloseable) {
            try {
                ((AutoCloseable) ds).close();
            } catch (Exception e) {
                log.warn("关闭租户数据源失败", e);
            }
        }
    }

    /**
     * 应用关闭时清理所有连接池
     */
    public void destroy() {
        dataSourceCache.values().forEach(TenantDataSourceManager::closeQuietly);
        dataSourceCache.clear();
    }
}