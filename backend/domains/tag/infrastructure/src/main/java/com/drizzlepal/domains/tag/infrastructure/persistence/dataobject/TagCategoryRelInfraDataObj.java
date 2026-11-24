package com.drizzlepal.domains.tag.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 标签↔类别关联数据对象（多对多，无审计列）。
 *
 * <p>
 * 物理表主键为复合主键 tag_id+category_id；MyBatis-Plus 不支持复合 @TableId， 故仅以 tag_id
 * 标注 @TableId 供 BaseMapper 定位，唯一性由数据库约束保证， 写入一律走 insertIgnore（ON CONFLICT DO
 * NOTHING）。
 * </p>
 */
@TableName("tag.tag_category_rel")
public class TagCategoryRelInfraDataObj implements InfrastructureDataObject {

    /**
     * 标签ID（复合主键的一部分）。
     */
    @TableId
    private String tagId;

    /**
     * 类别ID（复合主键的一部分）。
     */
    private String categoryId;

    /**
     * 关联创建时间。
     */
    private LocalDateTime createdAt;

    /** 获取标签ID（复合主键的一部分）。 */
    public String getTagId() {
        return tagId;
    }

    /** 设置标签ID（复合主键的一部分）。 */
    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

    /** 获取类别ID（复合主键的一部分）。 */
    public String getCategoryId() {
        return categoryId;
    }

    /** 设置类别ID（复合主键的一部分）。 */
    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    /** 获取关联创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置关联创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
