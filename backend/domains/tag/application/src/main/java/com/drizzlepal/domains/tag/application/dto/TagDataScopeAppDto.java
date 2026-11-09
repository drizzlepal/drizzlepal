package com.drizzlepal.domains.tag.application.dto;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 标签数据范围结果：判定语义与 auth 域统一口径（黑名单优先于白名单，类别与标签两级 AND， 类别级取「任一类别命中」），由
 * {@code AuthTagAuthorizationInfraPort} 在 infrastructure 层 委托
 * {@code ResourceAccessDecisionRpcApiResult} 收口执行；本类保留等价本地判定供应用层测试/无 auth
 * 依赖场景使用。
 */
public class TagDataScopeAppDto implements ApplicationDto {

    /** 操作人ID。 */
    private final String operatorId;

    /** 是否仅限自有数据。 */
    private final boolean selfOnly;

    /** 类别白名单。 */
    private final Set<String> categoryWhitelist;

    /** 类别黑名单。 */
    private final Set<String> categoryBlacklist;

    /** 标签白名单。 */
    private final Set<String> tagWhitelist;

    /** 标签黑名单。 */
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
    public TagDataScopeAppDto(String operatorId, boolean selfOnly, Set<String> categoryWhitelist,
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
    public static TagDataScopeAppDto all(String operatorId) {
        return new TagDataScopeAppDto(operatorId, false, Set.of(), Set.of(), Set.of(), Set.of());
    }

    /**
     * 判断是否允许访问指定标签（标签可属于多个类别，类别级判定取「任一类别命中」语义）。
     *
     * @param tagId
     *        标签ID
     * @param categoryIds
     *        标签所属类别ID集合
     * @param createdBy
     *        标签创建人
     * @return 允许访问返回 {@code true}
     */
    public boolean allowsTag(String tagId, Collection<String> categoryIds, String createdBy) {
        if (selfOnly && !operatorId.equals(createdBy)) {
            return false;
        }
        Collection<String> cats = categoryIds == null ? java.util.List.of() : categoryIds;
        if (!categoryBlacklist.isEmpty() && cats.stream().anyMatch(categoryBlacklist::contains)) {
            return false;
        }
        if (!categoryWhitelist.isEmpty() && cats.stream().noneMatch(categoryWhitelist::contains)) {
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

    /** 获取操作人ID。 */
    public String getOperatorId() {
        return operatorId;
    }

    /** 是否仅限自有数据。 */
    public boolean isSelfOnly() {
        return selfOnly;
    }

    /** 获取类别白名单。 */
    public Set<String> getCategoryWhitelist() {
        return categoryWhitelist;
    }

    /** 获取类别黑名单。 */
    public Set<String> getCategoryBlacklist() {
        return categoryBlacklist;
    }

    /** 获取标签白名单。 */
    public Set<String> getTagWhitelist() {
        return tagWhitelist;
    }

    /** 获取标签黑名单。 */
    public Set<String> getTagBlacklist() {
        return tagBlacklist;
    }

}
