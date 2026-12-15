package com.drizzlepal.domains.medgo.shift.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.medgo.shift.api.ShiftRpcApi;
import com.drizzlepal.domains.medgo.shift.api.result.ShiftBookingInfoRpcApiResult;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfoDomainValueObj;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfoDomainValueObj;

/**
 * 号源排班 Dubbo 门面实现（委托进程内仓储与端口，供跨子域/跨服务占号、释放）。
 */
@Component
@DubboService
public class ShiftBookingInfraApi implements ShiftRpcApi, InfrastructureApi {

    /**
     * 号源排班仓储
     */
    private final DoctorShiftRepositoryDomainRepository doctorShiftRepository;

    /**
     * 科室医生查询端口
     */
    private final StaffingQueryPortDomainPort staffingQueryPort;

    /**
     * 构造号源排班 Dubbo 门面实现。
     *
     * @param doctorShiftRepository 号源排班仓储
     * @param staffingQueryPort     科室医生查询端口
     */
    public ShiftBookingInfraApi(DoctorShiftRepositoryDomainRepository doctorShiftRepository,
            StaffingQueryPortDomainPort staffingQueryPort) {
        this.doctorShiftRepository = doctorShiftRepository;
        this.staffingQueryPort = staffingQueryPort;
    }

    @Override
    @TraceLog
    @RequirePermission("api.medgo.shift.read")
    public ShiftBookingInfoRpcApiResult findByShiftId(String shiftId) {

        return toResult(toInfo(requireShift(shiftId)));
    }

    @Override
    @TraceLog
    @RequirePermission("api.medgo.shift.book")
    public void tryOccupy(String shiftId) {

        if (doctorShiftRepository.tryOccupy(shiftId)) {
            return;
        }
        DoctorShiftDomainAggregate shift = requireShift(shiftId);
        if (shift.getStatus() != ShiftStatusDomainEnum.OPEN) {
            throw new ShiftClosedExceptionDomainException(shiftId);
        }
        throw new ShiftQuotaExhaustedExceptionDomainException(shiftId);
    }

    @Override
    @TraceLog
    @RequirePermission("api.medgo.shift.release")
    public void release(String shiftId) {

        doctorShiftRepository.release(shiftId);
    }

    private DoctorShiftDomainAggregate requireShift(String shiftId) {
        return doctorShiftRepository.findById(new DoctorShiftIdDomainValueObj(shiftId))
                .orElseThrow(() -> new ShiftNotFoundExceptionDomainException(shiftId));
    }

    private ShiftBookingInfoDomainValueObj toInfo(DoctorShiftDomainAggregate shift) {
        StaffingDoctorInfoDomainValueObj doctorInfo = staffingQueryPort.findDoctor(shift.getDoctorId())
                .orElseGet(() -> null);
        String doctorName = doctorInfo == null ? null : doctorInfo.getName();
        String doctorTitle = doctorInfo == null ? null : doctorInfo.getTitle();
        String deptName = staffingQueryPort.findDepartmentName(shift.getDeptId()).orElseGet(() -> null);
        return new ShiftBookingInfoDomainValueObj(shift.getId().getValue(), shift.getDoctorId(), doctorName,
                doctorTitle, shift.getDeptId(), deptName, shift.getDate(), shift.getPeriod(), shift.getTimeRange(),
                shift.getFee(), shift.getTotalQuota(), shift.getBookedQuota(), shift.getStatus().name());
    }

    private ShiftBookingInfoRpcApiResult toResult(ShiftBookingInfoDomainValueObj info) {
        return new ShiftBookingInfoRpcApiResult(info.getShiftId(), info.getDoctorId(), info.getDoctorName(),
                info.getDoctorTitle(), info.getDeptId(), info.getDeptName(), info.getDate(), info.getPeriod().name(),
                info.getTimeRange(), info.getFee(), info.getTotalQuota(), info.getBookedQuota(), info.getStatus());
    }

}
