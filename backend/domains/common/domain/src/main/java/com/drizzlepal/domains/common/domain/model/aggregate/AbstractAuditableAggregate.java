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

    /**
     * 创建人标识，记录聚合根的创建操作者。
     */
    private String createdBy;

    /**
     * 更新人标识，记录聚合根的最近一次更新操作者。
     */
    private String updatedBy;

    /**
     * 删除人标识，记录聚合根的软删除操作者。
     */
    private String deletedBy;

    /**
     * 软删除标志，true 表示聚合根已被逻辑删除。
     */
    private boolean deleted;

    /**
     * 创建时间，记录聚合根的初始写入时刻。
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间，记录聚合根的最近一次修改时刻。
     */
    private LocalDateTime updatedAt;

    /**
     * 删除时间，记录聚合根的软删除时刻。
     */
    private LocalDateTime deletedAt;

    /**
     * 获取创建人。
     *
     * @return 创建人
     */
    public String getCreatedBy() {
        return createdBy;
    }

    /**
     * 设置创建人。
     *
     * @param createdBy 创建人
     */
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    /**
     * 获取更新人。
     *
     * @return 更新人
     */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /**
     * 设置更新人。
     *
     * @param updatedBy 更新人
     */
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    /**
     * 获取删除人。
     *
     * @return 删除人
     */
    public String getDeletedBy() {
        return deletedBy;
    }

    /**
     * 设置删除人。
     *
     * @param deletedBy 删除人
     */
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

    /**
     * 设置软删除标志。
     *
     * @param deleted 是否已软删除
     */
    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    /**
     * 获取创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 设置创建时间。
     *
     * @param createdAt 创建时间
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * 获取更新时间。
     *
     * @return 更新时间
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 设置更新时间。
     *
     * @param updatedAt 更新时间
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * 获取删除时间。
     *
     * @return 删除时间
     */
    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    /**
     * 设置删除时间。
     *
     * @param deletedAt 删除时间
     */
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
