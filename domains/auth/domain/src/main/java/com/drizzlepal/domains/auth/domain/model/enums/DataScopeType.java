package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

public enum DataScopeType implements DomainEnum {

    ALL,

    SELF,

    TAG_CATEGORY_ID_WHITELIST,

    TAG_CATEGORY_ID_BLACKLIST,

    TAG_ID_WHITELIST,

    TAG_ID_BLACKLIST;

    /** 是否必须携带 ID 集合（白/黑名单策略必须给出目标 ID 集合）。 */
    public boolean requiresScopeValues() {
        return this == TAG_CATEGORY_ID_WHITELIST || this == TAG_CATEGORY_ID_BLACKLIST || this == TAG_ID_WHITELIST
                || this == TAG_ID_BLACKLIST;
    }

}
