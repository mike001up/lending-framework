package com.pig4cloud.pig.common.cache.serializer;

import com.pig4cloud.pig.common.core.context.TenantContextHolder;
import org.springframework.data.redis.serializer.StringRedisSerializer;

public class PrefixKeyStringRedisSerializer extends StringRedisSerializer {
    @Override
    public byte[] serialize(String value) {
        if (value == null) return super.serialize(null);
        String prefix = TenantContextHolder.getTenantIdOrDefault() + ":";
        return super.serialize(prefix + value);
    }
}