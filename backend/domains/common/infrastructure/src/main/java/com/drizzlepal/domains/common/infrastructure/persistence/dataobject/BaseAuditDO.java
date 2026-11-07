package com.drizzlepal.domains.common.infrastructure.persistence.dataobject;

/**
 * 带操作审计的实体表数据对象基类：在 {@link BaseDO} 之上补充创建人/更新人/删除人与删除时间列。
 */
public abstract class BaseAuditDO extends BaseDO {

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 删除人
     */
    private String deletedBy;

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

}
