package com.drizzlepal.domains.tag.domain.model.aggregate;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.tag.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotProvidedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagMergeInvalidExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;

/**
 * 标签聚合。
 *
 * <p>
 * 标签可同时属于多个类别（多对多），类别关系由 {@code tag_category_rel} 承载；标签不再持有单一
 * {@code categoryId}，而是维护一个有序类别集合。内置标签禁止删除且主键不可变。
 * </p>
 */
public class TagDomainAggregate extends AbstractAuditableAggregate {

    /** 标签标识。 */
    private final TagIdDomainValueObj id;

    /** 名称。 */
    private String name;

    /** URL 友好标识。 */
    private String slug;

    /** 颜色。 */
    private String color;

    /** 描述。 */
    private String description;

    /**
     * 系统内置标记：内置标签禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 所属类别标识集合（多对多），保持插入顺序。
     */
    private final Set<TagCategoryIdDomainValueObj> categoryIds = new LinkedHashSet<>();

    /**
     * 别名集合（全局唯一，由应用层保证），保持插入顺序。
     */
    private final Set<String> aliases = new LinkedHashSet<>();

    /**
     * 使用次数（跨域引用数之和，由应用层经引用端口维护的冗余计数）。
     */
    private int usageCount;

    /**
     * 构造标签聚合。
     *
     * @param id
     *        标签标识
     * @param name
     *        名称
     * @param slug
     *        URL 友好标识（可空）
     * @param color
     *        颜色
     * @param description
     *        描述
     * @param categoryIds
     *        所属类别标识集合
     */
    public TagDomainAggregate(TagIdDomainValueObj id, String name, String slug, String color, String description,
            Set<TagCategoryIdDomainValueObj> categoryIds) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.color = color;
        this.description = description;
        if (categoryIds != null) {
            categoryIds.forEach(this::addCategory);
        }
    }

    /** 获取标签标识。 */
    public TagIdDomainValueObj getId() {
        return id;
    }

    /** 获取标签名。 */
    public String getName() {
        return name;
    }

    /**
     * 重命名标签（名称唯一性由应用层/仓储保证）。
     *
     * @param name
     *        新名称
     */
    public void rename(String name) {
        this.name = name;
    }

    /** 获取 URL 友好标识。 */
    public String getSlug() {
        return slug;
    }

    /**
     * 修改 URL 友好标识（唯一性由应用层/仓储保证）。
     *
     * @param slug
     *        新 slug，可为空
     */
    public void changeSlug(String slug) {
        this.slug = slug;
    }

    /** 获取颜色。 */
    public String getColor() {
        return color;
    }

    /**
     * 修改标签颜色。
     *
     * @param color
     *        新颜色
     */
    public void recolor(String color) {
        this.color = color;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /**
     * 修改标签描述。
     *
     * @param description
     *        新描述
     */
    public void changeDescription(String description) {
        this.description = description;
    }

    /** 是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /**
     * 标记为系统内置。
     */
    public void markBuiltIn() {
        this.builtIn = true;
    }

    /**
     * 设置内置标记（仅供基础设施装配时从持久化状态恢复）。
     *
     * @param builtIn
     *        是否内置
     */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    /**
     * 获取所属类别标识集合（不可变视图）。
     *
     * @return 类别标识集合
     */
    public Set<TagCategoryIdDomainValueObj> getCategoryIds() {
        return Collections.unmodifiableSet(categoryIds);
    }

    /**
     * 判断是否属于指定类别。
     *
     * @param categoryId
     *        类别标识
     * @return 属于该类别返回 {@code true}
     */
    public boolean belongsToCategory(TagCategoryIdDomainValueObj categoryId) {
        return categoryIds.contains(categoryId);
    }

    /**
     * 加入指定类别（幂等）。
     *
     * @param categoryId
     *        类别标识
     */
    public void addCategory(TagCategoryIdDomainValueObj categoryId) {
        if (categoryId != null) {
            categoryIds.add(categoryId);
        }
    }

    /**
     * 退出指定类别。
     *
     * @param categoryId
     *        类别标识
     */
    public void removeCategory(TagCategoryIdDomainValueObj categoryId) {
        categoryIds.remove(categoryId);
    }

    /**
     * 整体替换类别集合（标签至少要属于一个类别）。
     *
     * @param newCategoryIds
     *        新类别标识集合
     * @throws TagCategoryNotProvidedExceptionDomainException
     *         未提供任何类别时抛出
     */
    public void replaceCategories(Set<TagCategoryIdDomainValueObj> newCategoryIds) {
        Set<TagCategoryIdDomainValueObj> next = newCategoryIds == null ? Set.of() : newCategoryIds;
        if (next.isEmpty()) {
            throw new TagCategoryNotProvidedExceptionDomainException();
        }
        categoryIds.clear();
        next.forEach(this::addCategory);
    }

    /**
     * 断言当前标签可被删除：内置标签需授权 {@code button.admin.builtin.delete} 方可删除。
     *
     * @param builtinDeleteGranted
     *        是否具备内置删除授权
     * @throws BuiltInEntityProtectedExceptionDomainException
     *         内置且未授权删除时抛出
     */
    public void assertDeletable(boolean builtinDeleteGranted) {
        if (builtIn && !builtinDeleteGranted) {
            throw new BuiltInEntityProtectedExceptionDomainException("标签", id.getValue());
        }
    }

    /**
     * 获取别名集合（不可变视图）。
     *
     * @return 别名集合
     */
    public Set<String> getAliases() {
        return Collections.unmodifiableSet(aliases);
    }

    /**
     * 加入一个别名（幂等，空别名忽略）。
     *
     * @param alias
     *        别名
     */
    public void addAlias(String alias) {
        if (alias != null && !alias.isBlank()) {
            aliases.add(alias.trim());
        }
    }

    /**
     * 移除一个别名（幂等）。
     *
     * @param alias
     *        别名
     */
    public void removeAlias(String alias) {
        aliases.remove(alias);
    }

    /**
     * 整体替换别名集合（空集合表示清空全部别名）。
     *
     * @param newAliases
     *        新别名集合
     */
    public void replaceAliases(Set<String> newAliases) {
        aliases.clear();
        if (newAliases != null) {
            newAliases.forEach(this::addAlias);
        }
    }

    /** 获取使用次数。 */
    public int getUsageCount() {
        return usageCount;
    }

    /**
     * 设置使用次数（仅供基础设施装配/统计回写）。
     *
     * @param usageCount
     *        使用次数
     */
    public void setUsageCount(int usageCount) {
        this.usageCount = usageCount;
    }

    /**
     * 断言当前标签可被合并进目标标签：不可自合并，目标不可为已删除标签。
     *
     * @param target
     *        合并目标标签
     * @throws TagMergeInvalidExceptionDomainException
     *         自合并或目标不可用时抛出
     */
    public void assertMergeableInto(TagDomainAggregate target) {
        if (target == null) {
            throw new TagMergeInvalidExceptionDomainException("合并目标标签不存在");
        }
        if (id.equals(target.getId())) {
            throw new TagMergeInvalidExceptionDomainException("标签不能合并到自身");
        }
        if (target.isDeleted()) {
            throw new TagMergeInvalidExceptionDomainException("合并目标标签已被删除");
        }
    }

    /**
     * 把源标签合并进当前标签：类别并集、别名并集、使用次数累加。
     *
     * @param source
     *        被合并的源标签
     */
    public void absorb(TagDomainAggregate source) {
        if (source == null) {
            return;
        }
        source.getCategoryIds().forEach(this::addCategory);
        source.getAliases().forEach(this::addAlias);
        this.usageCount += source.getUsageCount();
    }

}
