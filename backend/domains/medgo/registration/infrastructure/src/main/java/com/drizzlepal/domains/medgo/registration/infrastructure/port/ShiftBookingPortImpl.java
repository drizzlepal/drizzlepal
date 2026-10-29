package com.drizzlepal.domains.medgo.registration.infrastructure.port;

import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPort;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfo;
import com.drizzlepal.domains.medgo.shift.api.ShiftApiService;
import com.drizzlepal.domains.medgo.shift.api.result.ApiShiftBookingInfoResult;

/**
 * 号源预约端口实现：经 shift 子域 Dubbo 门面占号/释放（单体注入本地门面实现，微服务经注册中心）。
 */
@Component
public class ShiftBookingPortImpl implements ShiftBookingPort {

    @Resource
    private ShiftApiService shiftApiService;

    @Override
    public ShiftBookingInfo findByShiftId(String shiftId) {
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

    private ShiftBookingInfo toVO(ApiShiftBookingInfoResult result) {
        return new ShiftBookingInfo(result.getShiftId(), result.getDoctorId(), result.getDoctorName(),
                result.getDoctorTitle(), result.getDeptId(), result.getDeptName(), result.getDate(),
                SlotPeriod.valueOf(result.getPeriod()), result.getTimeRange(), result.getFee(), result.getTotalQuota(),
                result.getBookedQuota(), result.getStatus());
    }

}
