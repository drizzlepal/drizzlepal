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

    /**
     * 构造数据访问范围。
     *
     * @param selfOnly
     *        是否仅限自身数据
     * @param categoryWhitelist
     *        类别白名单
     * @param categoryBlacklist
     *        类别黑名单
     * @param tagWhitelist
     *        标签白名单
     * @param tagBlacklist
     *        标签黑名单
     */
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
