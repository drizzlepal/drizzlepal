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
    TAG_ID_BLACKLIST,

    /** 组织白名单 */
    ORGANIZATION_ID_WHITELIST,

    /** 组织黑名单 */
    ORGANIZATION_ID_BLACKLIST,

    /** 所有者白名单 */
    OWNER_ID_WHITELIST,

    /** 所有者黑名单 */
    OWNER_ID_BLACKLIST,

    /** 资源类型白名单 */
    RESOURCE_TYPE_WHITELIST,

    /** 资源类型黑名单 */
    RESOURCE_TYPE_BLACKLIST;

    /** 是否必须携带 ID 集合（白/黑名单策略必须给出目标 ID 集合）。 */
    public boolean requiresScopeValues() {
        return switch (this) {
            case TAG_CATEGORY_ID_WHITELIST, TAG_CATEGORY_ID_BLACKLIST, TAG_ID_WHITELIST, TAG_ID_BLACKLIST,
                    ORGANIZATION_ID_WHITELIST, ORGANIZATION_ID_BLACKLIST, OWNER_ID_WHITELIST, OWNER_ID_BLACKLIST,
                    RESOURCE_TYPE_WHITELIST, RESOURCE_TYPE_BLACKLIST ->
                true;
            default -> false;
        };
    }

}
