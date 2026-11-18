package com.pig4cloud.pig.common.mybatis.base;

import com.baomidou.mybatisplus.extension.service.IService;

public interface IBaseService<T> extends IService<T>{
    int saveIfAbsent(T entity);
    // int updateIfPresent(T entity);
}
