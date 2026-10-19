package com.drizzlepal.domains.common.domain.model.aggregate;

import java.time.LocalDateTime;

/**
 * 可审计领域聚合抽象基类。
 *
 * <p>
 * 组合两个正交领域特征构成抽象：聚合根身份特征 {@link DomainAggregate}（由
 * {@link AbstractDomainAggregate} 实现）与审计特征 {@link Auditable}。审计字段
 * （创建人/更新人/删除人及时间戳）由本类承载，统一"谁在何时操作"的领域口径； 审计字段是纯领域概念，不依赖任何基础设施，持久化列的映射由
 * infrastructure 层的 {@code BaseAuditDO} 承担，操作人来源由基础设施仓储在落库时统一注入。
 * </p>
 */
public abstract class AbstractAuditableAggregate extends AbstractDomainAggregate implements Auditable {

    private String createdBy;

    private String updatedBy;

    private String deletedBy;

    private boolean deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime deletedAt;

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public String getDeletedBy() {
        return deletedBy;
    }

    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }

    /** 是否已软删除。 */
    public boolean isDeleted() {
        return deleted;
    }

    /** 是否仍活跃（未软删除）。 */
    public boolean isActive() {
        return !deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }

    /** 标记创建：记录创建人与创建时间。 */
    public void markCreated(String operatorId) {
        this.createdBy = operatorId;
        this.createdAt = LocalDateTime.now();
    }

    /** 标记更新：记录更新人与更新时间。 */
    public void markUpdated(String operatorId) {
        this.updatedBy = operatorId;
        this.updatedAt = LocalDateTime.now();
    }

    /** 标记删除：置软删除状态并记录删除人与删除时间。 */
    public void markDeleted(String operatorId) {
        this.deleted = true;
        this.deletedBy = operatorId;
        this.deletedAt = LocalDateTime.now();
    }

}
