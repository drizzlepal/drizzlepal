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

    public TagDataScopeResult(String operatorId, boolean selfOnly, Set<String> categoryWhitelist,
            Set<String> categoryBlacklist, Set<String> tagWhitelist, Set<String> tagBlacklist) {
        this.operatorId = operatorId;
        this.selfOnly = selfOnly;
        this.categoryWhitelist = categoryWhitelist == null ? Set.of() : new LinkedHashSet<>(categoryWhitelist);
        this.categoryBlacklist = categoryBlacklist == null ? Set.of() : new LinkedHashSet<>(categoryBlacklist);
        this.tagWhitelist = tagWhitelist == null ? Set.of() : new LinkedHashSet<>(tagWhitelist);
        this.tagBlacklist = tagBlacklist == null ? Set.of() : new LinkedHashSet<>(tagBlacklist);
    }

    public static TagDataScopeResult all(String operatorId) {
        return new TagDataScopeResult(operatorId, false, Set.of(), Set.of(), Set.of(), Set.of());
    }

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
