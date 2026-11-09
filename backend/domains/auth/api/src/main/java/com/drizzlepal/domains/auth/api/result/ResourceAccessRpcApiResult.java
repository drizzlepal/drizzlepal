package com.drizzlepal.domains.auth.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

import java.util.List;

public class ResourceAccessRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 是否已授权访问该资源。
     */
    private final boolean granted;

    /**
     * 是否已配置数据范围策略。
     */
    private final boolean scopeConfigured;

    /**
     * 是否仅允许访问自有数据。
     */
    private final boolean selfOnly;

    /**
     * 标签类别白名单，命中即允许访问对应类别资源。
     */
    private final List<String> categoryWhitelist;

    /**
     * 标签类别黑名单，命中即拒绝访问对应类别资源。
     */
    private final List<String> categoryBlacklist;

    /**
     * 标签白名单，命中即允许访问对应标签资源。
     */
    private final List<String> tagWhitelist;

    /**
     * 标签黑名单，命中即拒绝访问对应标签资源。
     */
    private final List<String> tagBlacklist;

    /**
     * 组织白名单，命中即允许访问对应组织资源。
     */
    private final List<String> organizationWhitelist;

    /**
     * 组织黑名单，命中即拒绝访问对应组织资源。
     */
    private final List<String> organizationBlacklist;

    /**
     * 所有者白名单，命中即允许访问对应所有者资源。
     */
    private final List<String> ownerWhitelist;

    /**
     * 所有者黑名单，命中即拒绝访问对应所有者资源。
     */
    private final List<String> ownerBlacklist;

    /**
     * 资源类型白名单，命中即允许访问对应类型资源。
     */
    private final List<String> resourceTypeWhitelist;

    /**
     * 资源类型黑名单，命中即拒绝访问对应类型资源。
     */
    private final List<String> resourceTypeBlacklist;

    /**
     * 构造资源访问结果。
     *
     * @param granted
     *        是否授权
     * @param scopeConfigured
     *        是否配置了数据范围
     * @param selfOnly
     *        是否仅允许访问自有数据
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
    public ResourceAccessRpcApiResult(boolean granted, boolean scopeConfigured, boolean selfOnly,
            List<String> categoryWhitelist, List<String> categoryBlacklist, List<String> tagWhitelist,
            List<String> tagBlacklist, List<String> organizationWhitelist, List<String> organizationBlacklist,
            List<String> ownerWhitelist, List<String> ownerBlacklist, List<String> resourceTypeWhitelist,
            List<String> resourceTypeBlacklist) {
        this.granted = granted;
        this.scopeConfigured = scopeConfigured;
        this.selfOnly = selfOnly;
        this.categoryWhitelist = categoryWhitelist;
        this.categoryBlacklist = categoryBlacklist;
        this.tagWhitelist = tagWhitelist;
        this.tagBlacklist = tagBlacklist;
        this.organizationWhitelist = organizationWhitelist;
        this.organizationBlacklist = organizationBlacklist;
        this.ownerWhitelist = ownerWhitelist;
        this.ownerBlacklist = ownerBlacklist;
        this.resourceTypeWhitelist = resourceTypeWhitelist;
        this.resourceTypeBlacklist = resourceTypeBlacklist;
    }

    /** 是否已授权访问。 */
    public boolean isGranted() {
        return granted;
    }

    /** 是否已配置数据范围策略。 */
    public boolean isScopeConfigured() {
        return scopeConfigured;
    }

    /** 是否仅允许访问自有数据。 */
    public boolean isSelfOnly() {
        return selfOnly;
    }

    /** 获取标签类别白名单。 */
    public List<String> getCategoryWhitelist() {
        return categoryWhitelist;
    }

    /** 获取标签类别黑名单。 */
    public List<String> getCategoryBlacklist() {
        return categoryBlacklist;
    }

    /** 获取标签白名单。 */
    public List<String> getTagWhitelist() {
        return tagWhitelist;
    }

    /** 获取标签黑名单。 */
    public List<String> getTagBlacklist() {
        return tagBlacklist;
    }

    /** 获取组织白名单。 */
    public List<String> getOrganizationWhitelist() {
        return organizationWhitelist;
    }

    /** 获取组织黑名单。 */
    public List<String> getOrganizationBlacklist() {
        return organizationBlacklist;
    }

    /** 获取所有者白名单。 */
    public List<String> getOwnerWhitelist() {
        return ownerWhitelist;
    }

    /** 获取所有者黑名单。 */
    public List<String> getOwnerBlacklist() {
        return ownerBlacklist;
    }

    /** 获取资源类型白名单。 */
    public List<String> getResourceTypeWhitelist() {
        return resourceTypeWhitelist;
    }

    /** 获取资源类型黑名单。 */
    public List<String> getResourceTypeBlacklist() {
        return resourceTypeBlacklist;
    }

}
