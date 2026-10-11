package com.drizzlepal.domains.auth.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

import java.util.List;

public class ApiResourceAccessResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final boolean granted;

    private final boolean scopeConfigured;

    private final boolean selfOnly;

    private final List<String> categoryWhitelist;

    private final List<String> categoryBlacklist;

    private final List<String> tagWhitelist;

    private final List<String> tagBlacklist;

    private final List<String> organizationWhitelist;

    private final List<String> organizationBlacklist;

    private final List<String> ownerWhitelist;

    private final List<String> ownerBlacklist;

    private final List<String> resourceTypeWhitelist;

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
    public ApiResourceAccessResult(boolean granted, boolean scopeConfigured, boolean selfOnly,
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

    public boolean isGranted() {
        return granted;
    }

    public boolean isScopeConfigured() {
        return scopeConfigured;
    }

    public boolean isSelfOnly() {
        return selfOnly;
    }

    public List<String> getCategoryWhitelist() {
        return categoryWhitelist;
    }

    public List<String> getCategoryBlacklist() {
        return categoryBlacklist;
    }

    public List<String> getTagWhitelist() {
        return tagWhitelist;
    }

    public List<String> getTagBlacklist() {
        return tagBlacklist;
    }

    public List<String> getOrganizationWhitelist() {
        return organizationWhitelist;
    }

    public List<String> getOrganizationBlacklist() {
        return organizationBlacklist;
    }

    public List<String> getOwnerWhitelist() {
        return ownerWhitelist;
    }

    public List<String> getOwnerBlacklist() {
        return ownerBlacklist;
    }

    public List<String> getResourceTypeWhitelist() {
        return resourceTypeWhitelist;
    }

    public List<String> getResourceTypeBlacklist() {
        return resourceTypeBlacklist;
    }

}
