package com.pig4cloud.pig.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "gateway.security")
public class GatewaySecurityProperties {

	private List<String> ignoreUrls = new ArrayList<>(Arrays.asList(
			"/auth/token/check_token"
	));

	private List<String> deniedUrls = new ArrayList<>(Arrays.asList());

	private boolean authorizeEnabled = true;

	// private long permissionCacheTtlMs = 300000;

	private long ipCacheTtlSeconds = 300;

	private long ipCacheMaxSize = 10000;

	// private long permissionCacheMaxSize = 1000;

	/** 规则本地 TTL（毫秒），建议 60000~120000，靠 Redis evict 兜底 */
	private long ruleLocalTtlMs = 60_000;

	/** 用户权限本地 TTL（毫秒），建议 30000~60000 */
	private long permissionCacheTtlMs = 30_000;

	private int permissionCacheMaxSize = 10_000;

}
