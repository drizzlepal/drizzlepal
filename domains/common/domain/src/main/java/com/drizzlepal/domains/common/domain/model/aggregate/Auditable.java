package com.drizzlepal.domains.common.domain.model.aggregate;

import java.time.LocalDateTime;

/**
 * 可审计特征接口。
 *
 * <p>
 * 将"谁在何时创建/更新/删除"的审计语义表达为单一领域特征，与聚合根身份特征 {@link DomainAggregate}
 * 正交。聚合抽象基类可以自由组合 {@code DomainAggregate} + {@code Auditable} 两个特征构成不同的抽象（如
 * {@link AbstractAuditableAggregate}）， 而不需要审计的领域对象只需组合 {@code DomainAggregate}。
 * </p>
 *
 * <p>
 * 接口只声明审计契约（不持有实例字段，实例状态由实现类承载）。审计字段是纯领域概念， 不依赖任何基础设施；持久化列的映射由 infrastructure
 * 层的 {@code BaseAuditDO} 承担。
 * </p>
 */
public interface Auditable {

    /** 创建人。 */
    String getCreatedBy();

    /** 设置创建人。 */
    void setCreatedBy(String createdBy);

    /** 更新人。 */
    String getUpdatedBy();

    /** 设置更新人。 */
    void setUpdatedBy(String updatedBy);

    /** 删除人。 */
    String getDeletedBy();

    /** 设置删除人。 */
    void setDeletedBy(String deletedBy);

    /** 创建时间。 */
    LocalDateTime getCreatedAt();

    /** 设置创建时间。 */
    void setCreatedAt(LocalDateTime createdAt);

    /** 更新时间。 */
    LocalDateTime getUpdatedAt();

    /** 设置更新时间。 */
    void setUpdatedAt(LocalDateTime updatedAt);

    /** 删除时间。 */
    LocalDateTime getDeletedAt();

    /** 设置删除时间。 */
    void setDeletedAt(LocalDateTime deletedAt);

    /** 是否已软删除。 */
    boolean isDeleted();

    /** 设置软删除状态。 */
    void setDeleted(boolean deleted);

    /** 是否仍活跃（未软删除）。 */
    boolean isActive();

    /** 标记创建：记录创建人与创建时间。 */
    void markCreated(String operatorId);

    /** 标记更新：记录更新人与更新时间。 */
    void markUpdated(String operatorId);

    /** 标记删除：置软删除状态并记录删除人与删除时间。 */
    void markDeleted(String operatorId);

}
