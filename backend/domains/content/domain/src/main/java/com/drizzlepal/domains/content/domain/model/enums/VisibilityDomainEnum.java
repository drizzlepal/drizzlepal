package com.drizzlepal.domains.content.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 可见性。 */
public enum VisibilityDomainEnum implements DomainEnum {

    /** 私有，仅作者可见 */
    PRIVATE,
    /** 公开，可通过分享链接访问 */
    PUBLIC

}
