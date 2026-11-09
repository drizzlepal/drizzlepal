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

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 设置创建人。 */
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 设置更新人。 */
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    /** 获取删除人。 */
    public String getDeletedBy() {
        return deletedBy;
    }

    /** 设置删除人。 */
    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }

}
