package com.drizzlepal.domains.tag.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 标签别名数据对象（关联表：tag_alias）。
 *
 * <p>
 * 复合主键 tag_id+alias。MyBatis-Plus 不支持双 @TableId，故仅 tag_id 标注 @TableId 以供
 * selectById/.deleteById 等主键语义，唯一性由 DB 约束 uk_tag_alias_alias 与
 * insertIgnore/删除重插保证。
 * </p>
 */
@TableName("tag.tag_alias")
public class TagAliasInfraDataObj implements InfrastructureDataObject {

    /**
     * 标签ID（复合主键的一部分）。
     */
    @TableId
    private String tagId;

    /**
     * 标签别名。
     */
    @TableField
    private String alias;

    /** 获取标签ID（复合主键的一部分）。 */
    public String getTagId() {
        return tagId;
    }

    /** 设置标签ID（复合主键的一部分）。 */
    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

    /** 获取标签别名。 */
    public String getAlias() {
        return alias;
    }

    /** 设置标签别名。 */
    public void setAlias(String alias) {
        this.alias = alias;
    }

}
