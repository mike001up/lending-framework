/*
 * Copyright (c) 2020 pig4cloud Authors. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.pig4cloud.pig.common.mybatis;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pig4cloud.pig.common.mybatis.config.MybatisPlusMetaObjectHandler;
import com.pig4cloud.pig.common.mybatis.plugins.PigPaginationInnerInterceptor;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author lengleng
 * @date 2020-03-14
 * <p>
 * mybatis plus 统一配置
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class MybatisAutoConfiguration {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ObjectProvider<DataPermissionInterceptor> dataPermissionInterceptorProvider;

    @PostConstruct
    public void init() {
        JacksonTypeHandler.setObjectMapper(objectMapper);
        log.info("成功将自定义 ObjectMapper 注入到 JacksonTypeHandler");
    }

    /**
     * 全局唯一的 MybatisPlusInterceptor。
     * 收集容器里所有 InnerInterceptor Bean，按 @Order 升序依次添加。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor(List<InnerInterceptor> innerInterceptors) {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 数据权限保留原有的 ObjectProvider 注入方式（它的装配逻辑特殊）
        dataPermissionInterceptorProvider.ifAvailable(interceptor::addInnerInterceptor);
        // 其他插件按 @Order 排序后添加
        innerInterceptors.forEach(interceptor::addInnerInterceptor);
        return interceptor;
    }

    @Bean
    public MybatisPlusMetaObjectHandler mybatisPlusMetaObjectHandler() {
        return new MybatisPlusMetaObjectHandler();
    }
}