package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

public enum DataScopeType implements DomainEnum {

    /** 全部数据 */
    ALL,

    /** 仅自有数据 */
    SELF,

    /** 标签类别白名单 */
    TAG_CATEGORY_ID_WHITELIST,

    /** 标签类别黑名单 */
    TAG_CATEGORY_ID_BLACKLIST,

    /** 标签白名单 */
    TAG_ID_WHITELIST,

    /** 标签黑名单 */
    TAG_ID_BLACKLIST;

    /** 是否必须携带 ID 集合（白/黑名单策略必须给出目标 ID 集合）。 */
    public boolean requiresScopeValues() {
        return this == TAG_CATEGORY_ID_WHITELIST || this == TAG_CATEGORY_ID_BLACKLIST || this == TAG_ID_WHITELIST
                || this == TAG_ID_BLACKLIST;
    }

}
