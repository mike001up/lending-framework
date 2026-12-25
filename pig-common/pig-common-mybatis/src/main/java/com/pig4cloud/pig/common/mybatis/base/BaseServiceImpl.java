package com.pig4cloud.pig.common.mybatis.base;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pig4cloud.pig.common.core.exception.CheckedException;

import org.springframework.dao.DuplicateKeyException;

/**
 * 通用 Service 基类：提供"唯一键存在则跳过插入、返回 0"的能力。
 *
 * @param <M> Mapper 类型
 * @param <T> 实体类型
 */
public abstract class BaseServiceImpl<M extends BaseMapper<T>, T>
        extends ServiceImpl<M, T> implements IBaseService<T>{

    /**
     * 子类实现：根据实体构造"唯一键"的查询条件。
     * 例如：new LambdaQueryWrapper<Permission>()
     *          .eq(Permission::getPermissionKey, entity.getPermissionKey());
     */
    protected abstract LambdaQueryWrapper<T> buildUniqueKeyWrapper(T entity);

    /**
     * 唯一键存在则不插入，返回 0；
     * 唯一键不存在则插入，返回 1。
     * 并发场景下由数据库唯一索引兜底，落败方返回 0。
     */
    public T saveIfAbsent(T entity) {
        T existing = baseMapper.selectOne(buildUniqueKeyWrapper(entity));
        if (existing != null) {
            throw new CheckedException("记录已经存在");  // 或自定义异常
        }
        try {
            baseMapper.insert(entity);
            return entity;                          // MP 已回填 ID
        } catch (DuplicateKeyException e) {
           throw new CheckedException("记录已经存在");    // 并发落败也抛
        }
    }

    /**
     * 扩展点：唯一键冲突时的回调，子类可覆写用于日志、监控、区分具体唯一键等。
     * 默认空实现。
     */
    protected void onDuplicateKey(T entity, DuplicateKeyException e) {
        // no-op
    }
}
