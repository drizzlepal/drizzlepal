package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.LinkedHashSet;
import java.util.Set;

public class DataAccessScopeDomainValueObj extends AbstractDomainValueObject {

    /** 是否仅限自身数据。 */
    private final boolean selfOnly;

    /** 标签类别白名单（ID 集合）。 */
    private final Set<String> categoryWhitelist;

    /** 标签类别黑名单（ID 集合）。 */
    private final Set<String> categoryBlacklist;

    /** 标签白名单（ID 集合）。 */
    private final Set<String> tagWhitelist;

    /** 标签黑名单（ID 集合）。 */
    private final Set<String> tagBlacklist;

    /** 组织白名单（ID 集合）。 */
    private final Set<String> organizationWhitelist;

    /** 组织黑名单（ID 集合）。 */
    private final Set<String> organizationBlacklist;

    /** 所有者白名单（ID 集合）。 */
    private final Set<String> ownerWhitelist;

    /** 所有者黑名单（ID 集合）。 */
    private final Set<String> ownerBlacklist;

    /** 资源类型白名单（ID 集合）。 */
    private final Set<String> resourceTypeWhitelist;

    /** 资源类型黑名单（ID 集合）。 */
    private final Set<String> resourceTypeBlacklist;

    /**
     * 构造数据访问范围。
     *
     * @param selfOnly
     *        是否仅限自身数据
     * @param categoryWhitelist
     *        标签类别白名单
     * @param categoryBlacklist
     *        标签类别黑名单
     * @param tagWhitelist
     *        标签白名单
     * @param tagBlacklist
     *        标签黑名单
     */
    public DataAccessScopeDomainValueObj(boolean selfOnly, Set<String> categoryWhitelist, Set<String> categoryBlacklist,
            Set<String> tagWhitelist, Set<String> tagBlacklist) {
        this(selfOnly, categoryWhitelist, categoryBlacklist, tagWhitelist, tagBlacklist, Set.of(), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of());
    }

    /**
     * 构造完整数据访问范围。
     *
     * @param selfOnly
     *        是否仅限自身数据
     * @param categoryWhitelist
     *        标签类别白名单
     * @param categoryBlacklist
     *        标签类别黑名单
     * @param tagWhitelist
     *        标签白名单
     * @param tagBlacklist
     *        标签黑名单
     * @param organizationWhitelist
     *        组织白名单
     * @param organizationBlacklist
     *        组织黑名单
     * @param ownerWhitelist
     *        所有者白名单
     * @param ownerBlacklist
     *        所有者黑名单
     * @param resourceTypeWhitelist
     *        资源类型白名单
     * @param resourceTypeBlacklist
     *        资源类型黑名单
     */
    public DataAccessScopeDomainValueObj(boolean selfOnly, Set<String> categoryWhitelist, Set<String> categoryBlacklist,
            Set<String> tagWhitelist, Set<String> tagBlacklist, Set<String> organizationWhitelist,
            Set<String> organizationBlacklist, Set<String> ownerWhitelist, Set<String> ownerBlacklist,
            Set<String> resourceTypeWhitelist, Set<String> resourceTypeBlacklist) {
        this.selfOnly = selfOnly;
        this.categoryWhitelist = categoryWhitelist == null ? Set.of() : new LinkedHashSet<>(categoryWhitelist);
        this.categoryBlacklist = categoryBlacklist == null ? Set.of() : new LinkedHashSet<>(categoryBlacklist);
        this.tagWhitelist = tagWhitelist == null ? Set.of() : new LinkedHashSet<>(tagWhitelist);
        this.tagBlacklist = tagBlacklist == null ? Set.of() : new LinkedHashSet<>(tagBlacklist);
        this.organizationWhitelist = organizationWhitelist == null
                ? Set.of()
                : new LinkedHashSet<>(organizationWhitelist);
        this.organizationBlacklist = organizationBlacklist == null
                ? Set.of()
                : new LinkedHashSet<>(organizationBlacklist);
        this.ownerWhitelist = ownerWhitelist == null ? Set.of() : new LinkedHashSet<>(ownerWhitelist);
        this.ownerBlacklist = ownerBlacklist == null ? Set.of() : new LinkedHashSet<>(ownerBlacklist);
        this.resourceTypeWhitelist = resourceTypeWhitelist == null
                ? Set.of()
                : new LinkedHashSet<>(resourceTypeWhitelist);
        this.resourceTypeBlacklist = resourceTypeBlacklist == null
                ? Set.of()
                : new LinkedHashSet<>(resourceTypeBlacklist);
    }

    /** 构造不限制数据访问范围的实例。 */
    public static DataAccessScopeDomainValueObj all() {
        return new DataAccessScopeDomainValueObj(false, Set.of(), Set.of(), Set.of(), Set.of());
    }

    /** 是否仅限自身数据。 */
    public boolean isSelfOnly() {
        return selfOnly;
    }

    /** 获取标签类别白名单。 */
    public Set<String> getCategoryWhitelist() {
        return categoryWhitelist;
    }

    /** 获取标签类别黑名单。 */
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

    /** 获取组织白名单。 */
    public Set<String> getOrganizationWhitelist() {
        return organizationWhitelist;
    }

    /** 获取组织黑名单。 */
    public Set<String> getOrganizationBlacklist() {
        return organizationBlacklist;
    }

    /** 获取所有者白名单。 */
    public Set<String> getOwnerWhitelist() {
        return ownerWhitelist;
    }

    /** 获取所有者黑名单。 */
    public Set<String> getOwnerBlacklist() {
        return ownerBlacklist;
    }

    /** 获取资源类型白名单。 */
    public Set<String> getResourceTypeWhitelist() {
        return resourceTypeWhitelist;
    }

    /** 获取资源类型黑名单。 */
    public Set<String> getResourceTypeBlacklist() {
        return resourceTypeBlacklist;
    }

}
