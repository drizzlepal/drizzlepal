package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

public enum UserStatusDomainEnum implements DomainEnum {

    /** 启用 */
    ACTIVE,
    /** 停用 */
    INACTIVE,
    /** 锁定 */
    LOCKED,
    /** 已删除 */
    DELETED

}
