package com.drizzlepal.domains.medgo.registration.infrastructure.port;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPortDomainPort;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfoDomainValueObj;
import com.drizzlepal.domains.medgo.shift.api.ShiftRpcApi;
import com.drizzlepal.domains.medgo.shift.api.result.ShiftBookingInfoRpcApiResult;

/**
 * 号源预约端口实现：经 shift 子域 Dubbo 门面占号/释放（单体注入本地门面实现，微服务经注册中心）。
 */
@Component
public  class ShiftBookingInfraPort implements ShiftBookingPortDomainPort, InfrastructurePort {

    @Resource
    private ShiftRpcApi shiftApiService;

    @Override
    public ShiftBookingInfoDomainValueObj findByShiftId(String shiftId) {
        return toVO(shiftApiService.findByShiftId(shiftId));
    }

    @Override
    public void tryOccupy(String shiftId) {
        shiftApiService.tryOccupy(shiftId);
    }

    @Override
    public void release(String shiftId) {
        shiftApiService.release(shiftId);
    }

    private ShiftBookingInfoDomainValueObj toVO(ShiftBookingInfoRpcApiResult result) {
        return new ShiftBookingInfoDomainValueObj(result.getShiftId(), result.getDoctorId(), result.getDoctorName(),
                result.getDoctorTitle(), result.getDeptId(), result.getDeptName(), result.getDate(),
                SlotPeriodDomainEnum.valueOf(result.getPeriod()), result.getTimeRange(), result.getFee(), result.getTotalQuota(),
                result.getBookedQuota(), result.getStatus());
    }

}
