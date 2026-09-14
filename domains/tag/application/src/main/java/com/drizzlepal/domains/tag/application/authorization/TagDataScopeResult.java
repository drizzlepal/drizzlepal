package com.drizzlepal.domains.tag.application.authorization;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import java.util.LinkedHashSet;
import java.util.Set;

public class TagDataScopeResult extends AbstractApplicationResult {

    private final String operatorId;

    private final boolean selfOnly;

    private final Set<String> categoryWhitelist;

    private final Set<String> categoryBlacklist;

    private final Set<String> tagWhitelist;

    private final Set<String> tagBlacklist;

    /**
     * 构造标签数据范围结果。
     *
     * @param operatorId
     *        操作人ID
     * @param selfOnly
     *        是否仅限自有数据
     * @param categoryWhitelist
     *        类别白名单
     * @param categoryBlacklist
     *        类别黑名单
     * @param tagWhitelist
     *        标签白名单
     * @param tagBlacklist
     *        标签黑名单
     */
    public TagDataScopeResult(String operatorId, boolean selfOnly, Set<String> categoryWhitelist,
            Set<String> categoryBlacklist, Set<String> tagWhitelist, Set<String> tagBlacklist) {
        this.operatorId = operatorId;
        this.selfOnly = selfOnly;
        this.categoryWhitelist = categoryWhitelist == null ? Set.of() : new LinkedHashSet<>(categoryWhitelist);
        this.categoryBlacklist = categoryBlacklist == null ? Set.of() : new LinkedHashSet<>(categoryBlacklist);
        this.tagWhitelist = tagWhitelist == null ? Set.of() : new LinkedHashSet<>(tagWhitelist);
        this.tagBlacklist = tagBlacklist == null ? Set.of() : new LinkedHashSet<>(tagBlacklist);
    }

    /**
     * 构造不限制数据范围的结果（全部放行）。
     *
     * @param operatorId
     *        操作人ID
     * @return 不受限的数据范围结果
     */
    public static TagDataScopeResult all(String operatorId) {
        return new TagDataScopeResult(operatorId, false, Set.of(), Set.of(), Set.of(), Set.of());
    }

    /**
     * 判断是否允许访问指定标签。
     *
     * @param tagId
     *        标签ID
     * @param categoryId
     *        标签所属类别ID
     * @param createdBy
     *        标签创建人
     * @return 允许访问返回 {@code true}
     */
    public boolean allowsTag(String tagId, String categoryId, String createdBy) {
        if (selfOnly && !operatorId.equals(createdBy)) {
            return false;
        }
        if (!categoryBlacklist.isEmpty() && categoryBlacklist.contains(categoryId)) {
            return false;
        }
        if (!categoryWhitelist.isEmpty() && !categoryWhitelist.contains(categoryId)) {
            return false;
        }
        if (!tagBlacklist.isEmpty() && tagBlacklist.contains(tagId)) {
            return false;
        }
        if (!tagWhitelist.isEmpty() && !tagWhitelist.contains(tagId)) {
            return false;
        }
        return true;
    }

    /**
     * 判断是否允许访问指定标签类别。
     *
     * @param categoryId
     *        类别ID
     * @param createdBy
     *        类别创建人
     * @return 允许访问返回 {@code true}
     */
    public boolean allowsTagCategory(String categoryId, String createdBy) {
        if (selfOnly && !operatorId.equals(createdBy)) {
            return false;
        }
        if (!categoryBlacklist.isEmpty() && categoryBlacklist.contains(categoryId)) {
            return false;
        }
        if (!categoryWhitelist.isEmpty() && !categoryWhitelist.contains(categoryId)) {
            return false;
        }
        return true;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public boolean isSelfOnly() {
        return selfOnly;
    }

    public Set<String> getCategoryWhitelist() {
        return categoryWhitelist;
    }

    public Set<String> getCategoryBlacklist() {
        return categoryBlacklist;
    }

    public Set<String> getTagWhitelist() {
        return tagWhitelist;
    }

    public Set<String> getTagBlacklist() {
        return tagBlacklist;
    }

}
