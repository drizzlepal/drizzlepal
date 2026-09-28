package com.drizzlepal.domains.medgo.shift.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfo;

/**
 * 号源预约端口（供 registration 子域在同进程内复用）。
 */
public interface ShiftBookingPort extends DomainPort {

    /** 按排班标识查询号源信息，不存在抛 {@link com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundException}。 */
    ShiftBookingInfo findByShiftId(String shiftId);

    /** 原子占用一个号源；已停诊抛 {@link com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedException}，约满抛
     * {@link com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedException}。 */
    void tryOccupy(String shiftId);

    /** 释放一个号源。 */
    void release(String shiftId);

}