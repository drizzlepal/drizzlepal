package com.drizzlepal.domains.auth.application.dto;

import java.util.LinkedHashSet;
import java.util.Set;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 归一化数据范围过滤器：多角色策略合成后的 selfOnly + 各黑名单集合。
 *
 * <p>
 * 语义：selfOnly 时仅允许访问 createdBy == operatorId 的数据；黑名单命中任一值即拒绝；
 * 白名单已由合成阶段收敛为空集（ALL 策略清空维度限制），本过滤器只表达「黑名单 + selfOnly」。
 * </p>
 */
public class DataScopeFilterAppDto implements ApplicationDto {

    /**
     * 是否仅限自有数据
     */
    private final boolean selfOnly;

    /**
     * 类别黑名单
     */
    private final Set<String> categoryBlacklist;

    /**
     * 标签黑名单
     */
    private final Set<String> tagBlacklist;

    /**
     * 组织黑名单
     */
    private final Set<String> organizationBlacklist;

    /**
     * 所有者黑名单
     */
    private final Set<String> ownerBlacklist;

    /**
     * 资源类型黑名单
     */
    private final Set<String> resourceTypeBlacklist;

    /**
     * 构造数据范围过滤器。
     *
     * @param selfOnly
     *        是否仅限自有数据
     * @param categoryBlacklist
     *        类别黑名单
     * @param tagBlacklist
     *        标签黑名单
     * @param organizationBlacklist
     *        组织黑名单
     * @param ownerBlacklist
     *        所有者黑名单
     * @param resourceTypeBlacklist
     *        资源类型黑名单
     */
    public DataScopeFilterAppDto(boolean selfOnly, Set<String> categoryBlacklist, Set<String> tagBlacklist,
            Set<String> organizationBlacklist, Set<String> ownerBlacklist, Set<String> resourceTypeBlacklist) {
        this.selfOnly = selfOnly;
        this.categoryBlacklist = categoryBlacklist == null ? Set.of() : new LinkedHashSet<>(categoryBlacklist);
        this.tagBlacklist = tagBlacklist == null ? Set.of() : new LinkedHashSet<>(tagBlacklist);
        this.organizationBlacklist = organizationBlacklist == null
                ? Set.of()
                : new LinkedHashSet<>(organizationBlacklist);
        this.ownerBlacklist = ownerBlacklist == null ? Set.of() : new LinkedHashSet<>(ownerBlacklist);
        this.resourceTypeBlacklist = resourceTypeBlacklist == null
                ? Set.of()
                : new LinkedHashSet<>(resourceTypeBlacklist);
    }

    /** 构造不限制数据范围的过滤器。 */
    public static DataScopeFilterAppDto allowAll() {
        return new DataScopeFilterAppDto(false, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
    }

    /** 是否仅限自有数据。 */
    public boolean isSelfOnly() {
        return selfOnly;
    }

    /** 获取类别黑名单。 */
    public Set<String> getCategoryBlacklist() {
        return categoryBlacklist;
    }

    /** 获取标签黑名单。 */
    public Set<String> getTagBlacklist() {
        return tagBlacklist;
    }

    /** 获取组织黑名单。 */
    public Set<String> getOrganizationBlacklist() {
        return organizationBlacklist;
    }

    /** 获取所有者黑名单。 */
    public Set<String> getOwnerBlacklist() {
        return ownerBlacklist;
    }

    /** 获取资源类型黑名单。 */
    public Set<String> getResourceTypeBlacklist() {
        return resourceTypeBlacklist;
    }

}
