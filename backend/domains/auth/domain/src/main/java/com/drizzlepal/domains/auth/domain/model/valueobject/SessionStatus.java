package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

public enum SessionStatus implements DomainEnum {

    /** 启用状态。 */
    ACTIVE,
    /** 已撤销状态。 */
    REVOKED,
    /** 已过期状态。 */
    EXPIRED

}
