package com.pig4cloud.pig.common.mybatis.base;

import com.baomidou.mybatisplus.extension.service.IService;

public interface IBaseService<T> extends IService<T>{
    /**
     * 根据唯一键，确定是否执行插入记录操作
     * @param entity
     * @return
     */
    T saveIfAbsent(T entity);
}
