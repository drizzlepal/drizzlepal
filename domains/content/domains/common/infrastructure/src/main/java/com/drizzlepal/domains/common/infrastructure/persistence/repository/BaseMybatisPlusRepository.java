package com.drizzlepal.domains.common.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;
import com.drizzlepal.domains.common.infrastructure.component.AbstractInfrastructureComponent;

/**
 * 实体仓储基类：收敛各业务域实体表的插入/更新二合一（upsert）、按主键查活跃记录与软删除的公共流程。 子类只需注入具体 Mapper 并在
 * {@code beforeCreate}/{@code beforeUpdate} 钩子中补充领域特有的审计字段 （如操作人）。软删除统一把
 * {@code deleted} 置为 {@code true} 并刷新 {@code updated_at}。
 *
 * @param <M>
 *        MyBatis-Plus Mapper 类型
 * @param <D>
 *        实体表数据对象类型（继承 {@link BaseDO}）
 */
public abstract class BaseMybatisPlusRepository<M extends BaseMapper<D>, D extends BaseDO>
        extends
            AbstractInfrastructureComponent {

    /** MyBatis-Plus Mapper 实例。 */
    protected final M mapper;

    protected BaseMybatisPlusRepository(M mapper) {
        this.mapper = mapper;
    }

    /**
     * 按主键 upsert：不存在则设置 deleted=false 与创建/更新时间后插入； 已存在则保留原有 createdAt 与 deleted
     * 并刷新 updatedAt 后更新。创建与更新前分别回调 {@link #beforeCreate}/{@link #beforeUpdate}。
     */
    protected D saveOrUpdate(D dataObject) {
        D existed = mapper.selectById(dataObject.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            dataObject.setDeleted(Boolean.FALSE);
            dataObject.setCreatedAt(now);
            dataObject.setUpdatedAt(now);
            beforeCreate(dataObject, now);
            mapper.insert(dataObject);
        } else if (Boolean.TRUE.equals(existed.getDeleted())) {
            dataObject.setDeleted(Boolean.FALSE);
            dataObject.setCreatedAt(existed.getCreatedAt());
            dataObject.setUpdatedAt(now);
            beforeUpdate(existed, dataObject, now);
            mapper.updateById(dataObject);
        } else {
            dataObject.setCreatedAt(existed.getCreatedAt());
            dataObject.setUpdatedAt(now);
            dataObject.setDeleted(existed.getDeleted());
            beforeUpdate(existed, dataObject, now);
            mapper.updateById(dataObject);
        }
        return dataObject;
    }

    /** 按主键查询未软删除记录，软删除或不存在返回 {@link Optional#empty()}。 */
    protected Optional<D> findActiveById(String id) {
        D dataObject = mapper.selectById(id);
        if (dataObject == null || Boolean.TRUE.equals(dataObject.getDeleted())) {
            return Optional.empty();
        }
        return Optional.of(dataObject);
    }

    /** 软删除：把传入的数据对象（已含主键）置 deleted=true 并刷新 updatedAt 后更新。 */
    protected void softDeleteById(D dataObject) {
        dataObject.setDeleted(Boolean.TRUE);
        dataObject.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(dataObject);
    }

    /** 创建前钩子：默认空实现，子类可补充审计字段（如操作人）。 */
    protected void beforeCreate(D current, LocalDateTime now) {}

    /** 更新前钩子：默认空实现，子类可保留/刷新审计字段。 */
    protected void beforeUpdate(D existed, D current, LocalDateTime now) {}

}
