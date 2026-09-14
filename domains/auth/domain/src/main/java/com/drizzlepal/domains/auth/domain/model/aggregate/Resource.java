package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class Resource extends AbstractAuditableAggregate {

    private ResourceId id;

    private ResourceType type;

    private String name;

    /**
     * 系统内置标记：内置实体禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 唯一标签（最多一个，来自 tag 域统一分类树）；为空表示未绑定标签
     */
    private String tagId;

    /**
     * 构造资源聚合根。
     *
     * @param id
     *        资源ID
     * @param type
     *        资源类型
     * @param name
     *        资源名称
     */
    public Resource(ResourceId id, ResourceType type, String name) {
        this.id = id;
        this.type = type;
        this.name = name;
    }

    public ResourceId getId() {
        return id;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    public ResourceType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public String getTagId() {
        return tagId;
    }

    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

}
