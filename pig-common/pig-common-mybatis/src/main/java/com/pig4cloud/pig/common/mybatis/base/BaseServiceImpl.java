package com.pig4cloud.pig.common.mybatis.base;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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
    public int saveIfAbsent(T entity) {
        // 1. 先查：绝大多数"已存在"场景在这里直接返回，零异常开销
        Long count = baseMapper.selectCount(buildUniqueKeyWrapper(entity));
        if (count != null && count > 0) {
            return 0;
        }

        // 2. 不存在则插入；并发下若被抢先，靠唯一索引 + 异常兜底
        try {
            baseMapper.insert(entity);
            return 1;
        } catch (DuplicateKeyException e) {
            // 其他线程/事务已经插入，本次视为"已存在"
            onDuplicateKey(entity, e);
            return 0;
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
