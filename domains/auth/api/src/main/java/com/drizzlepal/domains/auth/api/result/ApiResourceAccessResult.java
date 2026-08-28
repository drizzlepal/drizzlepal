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

    public ApiResourceAccessResult(boolean granted, boolean scopeConfigured, boolean selfOnly,
            List<String> categoryWhitelist, List<String> categoryBlacklist, List<String> tagWhitelist,
            List<String> tagBlacklist) {
        this.granted = granted;
        this.scopeConfigured = scopeConfigured;
        this.selfOnly = selfOnly;
        this.categoryWhitelist = categoryWhitelist;
        this.categoryBlacklist = categoryBlacklist;
        this.tagWhitelist = tagWhitelist;
        this.tagBlacklist = tagBlacklist;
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

}
