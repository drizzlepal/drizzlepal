package com.drizzlepal.domains.medgo.registration.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfoDomainValueObj;

/**
 * 号源预约端口（registration 子域消费 shift 子域能力，经 Dubbo 门面适配）。
 */
public interface ShiftBookingPortDomainPort extends DomainPort {

    /**
     * 按排班标识查询号源信息。
     *
     * @param shiftId
     *        号源排班标识
     * @return 号源信息，排班不存在时抛出领域异常
     */
    ShiftBookingInfoDomainValueObj findByShiftId(String shiftId);

    /**
     * 原子占用一个号源；排班已停诊或约满时抛出对应领域异常。
     *
     * @param shiftId
     *        号源排班标识
     */
    void tryOccupy(String shiftId);

    /**
     * 释放一个号源。
     *
     * @param shiftId
     *        号源排班标识
     */
    void release(String shiftId);

}
