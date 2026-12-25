package com.pig4cloud.pig.common.core.service;

/**
 * 服务令牌缓存服务（由安全模块实现）
 */
public interface ServiceTokenCacheService {
   
    /**
     * 获取或刷新服务令牌（自动处理缓存）
     * @return 令牌字符串
     */
    String getOrRefreshToken();

}
