package com.drizzlepal.domains.medgo.registration.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 挂号单状态。 */
public enum RegistrationStatusDomainEnum implements DomainEnum {

    /** 待支付（已锁定号源）。 */
    PENDING,
    /** 已支付，待就诊。 */
    PAID,
    /** 已取消（含已释放号源）。 */
    CANCELLED,
    /** 已完成就诊。 */
    COMPLETED,
    /** 已退号（停诊等原因，号源已释放）。 */
    CLOSED

}