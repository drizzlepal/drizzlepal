package com.drizzlepal.domains.common.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.AbstractPersistenceDataObject;

/**
 * 实体表数据对象基类：收敛各业务域实体表共有的主键与软删除/时间戳列。 子类保留 {@code @TableName}
 * 并声明各自业务字段；MyBatis-Plus 会沿继承层级映射字段。
 */
public abstract class BaseDO extends AbstractPersistenceDataObject {

    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    private Boolean deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(Boolean deleted) {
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

}
