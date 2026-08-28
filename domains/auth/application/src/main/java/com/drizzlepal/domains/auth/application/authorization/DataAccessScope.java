package com.drizzlepal.domains.auth.application.authorization;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.LinkedHashSet;
import java.util.Set;

public class DataAccessScope extends AbstractDomainValueObject {

    private final boolean selfOnly;

    private final Set<String> categoryWhitelist;

    private final Set<String> categoryBlacklist;

    private final Set<String> tagWhitelist;

    private final Set<String> tagBlacklist;

    public DataAccessScope(boolean selfOnly, Set<String> categoryWhitelist, Set<String> categoryBlacklist,
            Set<String> tagWhitelist, Set<String> tagBlacklist) {
        this.selfOnly = selfOnly;
        this.categoryWhitelist = categoryWhitelist == null ? Set.of() : new LinkedHashSet<>(categoryWhitelist);
        this.categoryBlacklist = categoryBlacklist == null ? Set.of() : new LinkedHashSet<>(categoryBlacklist);
        this.tagWhitelist = tagWhitelist == null ? Set.of() : new LinkedHashSet<>(tagWhitelist);
        this.tagBlacklist = tagBlacklist == null ? Set.of() : new LinkedHashSet<>(tagBlacklist);
    }

    public static DataAccessScope all() {
        return new DataAccessScope(false, Set.of(), Set.of(), Set.of(), Set.of());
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
