package com.drizzlepal.domains.medgo.shift.infrastructure.api;

import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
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

    private final DoctorShiftRepositoryDomainRepository doctorShiftRepository;

    private final StaffingQueryPortDomainPort staffingQueryPort;

    /**
     * 构造号源排班 Dubbo 门面实现。
     *
     * @param doctorShiftRepository
     *        号源排班仓储
     * @param staffingQueryPort
     *        科室医生查询端口
     */
    public ShiftBookingInfraApi(DoctorShiftRepositoryDomainRepository doctorShiftRepository,
            StaffingQueryPortDomainPort staffingQueryPort) {
        this.doctorShiftRepository = doctorShiftRepository;
        this.staffingQueryPort = staffingQueryPort;
    }

    @Override
    public ShiftBookingInfoRpcApiResult findByShiftId(String shiftId) {
        LogUtils.interfaceLog("Dubbo 门面调用 ShiftRpcApi.findByShiftId shiftId={}", shiftId);
        return toResult(toInfo(requireShift(shiftId)));
    }

    @Override
    public void tryOccupy(String shiftId) {
        LogUtils.interfaceLog("Dubbo 门面调用 ShiftRpcApi.tryOccupy shiftId={}", shiftId);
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
    public void release(String shiftId) {
        LogUtils.interfaceLog("Dubbo 门面调用 ShiftRpcApi.release shiftId={}", shiftId);
        doctorShiftRepository.release(shiftId);
    }

    private DoctorShiftDomainAggregate requireShift(String shiftId) {
        return doctorShiftRepository.findById(new DoctorShiftIdDomainValueObj(shiftId))
                .orElseThrow(() -> new ShiftNotFoundExceptionDomainException(shiftId));
    }

    private ShiftBookingInfoDomainValueObj toInfo(DoctorShiftDomainAggregate shift) {
        StaffingDoctorInfoDomainValueObj doctorInfo = staffingQueryPort.findDoctor(shift.getDoctorId()).orElse(null);
        String doctorName = doctorInfo == null ? null : doctorInfo.getName();
        String doctorTitle = doctorInfo == null ? null : doctorInfo.getTitle();
        String deptName = staffingQueryPort.findDepartmentName(shift.getDeptId()).orElse(null);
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
