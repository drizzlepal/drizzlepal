package com.drizzlepal.domains.medgo.shift.api;

import com.drizzlepal.domains.common.api.RpcApi;
import com.drizzlepal.domains.medgo.shift.api.result.ShiftBookingInfoRpcApiResult;

/**
 * 号源排班 Dubbo 门面（供其他子域/服务跨进程占号、释放号源）。
 */
public interface ShiftRpcApi extends RpcApi {

    /**
     * 按排班标识查询号源信息。
     *
     * @param shiftId
     *        号源排班标识
     * @return 号源信息，排班不存在时抛出领域异常
     */
    ShiftBookingInfoRpcApiResult findByShiftId(String shiftId);

    /**
     * 原子占用一个号源。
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
