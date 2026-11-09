package com.drizzlepal.domains.common.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

/**
 * 实体表数据对象基类：收敛各业务域实体表共有的主键与软删除/时间戳列。 子类保留 {@code @TableName}
 * 并声明各自业务字段；MyBatis-Plus 会沿继承层级映射字段。
 */
public abstract class BaseDO implements InfrastructureDataObject {

    /**
     * 主键 ID
     */
    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    /**
     * 软删除标记
     */
    private Boolean deleted;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 删除时间
     */
    private LocalDateTime deletedAt;

    /** 获取主键 ID。 */
    public String getId() {
        return id;
    }

    /** 设置主键 ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取软删除标记。 */
    public Boolean getDeleted() {
        return deleted;
    }

    /** 设置软删除标记。 */
    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 设置更新时间。 */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** 获取删除时间。 */
    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    /** 设置删除时间。 */
    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
