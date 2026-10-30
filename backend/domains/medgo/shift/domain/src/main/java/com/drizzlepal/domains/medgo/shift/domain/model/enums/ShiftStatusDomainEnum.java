package com.drizzlepal.domains.medgo.shift.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 排班状态。 */
public enum ShiftStatusDomainEnum implements DomainEnum {

    /** 开放挂号（有号可约）。 */
    OPEN,
    /** 已停诊（管理员停诊，不可约）。 */
    CLOSED

}