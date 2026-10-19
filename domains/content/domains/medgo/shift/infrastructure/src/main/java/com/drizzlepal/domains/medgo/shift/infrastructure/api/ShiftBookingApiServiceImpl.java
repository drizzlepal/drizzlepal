package com.drizzlepal.domains.medgo.shift.infrastructure.api;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.medgo.shift.api.result.ApiShiftBookingInfoResult;
import com.drizzlepal.domains.medgo.shift.api.service.ShiftApiService;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedException;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatus;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfo;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfo;

/**
 * 号源排班 Dubbo 门面实现（委托进程内仓储与端口，供跨子域/跨服务占号、释放）。
 */
@Component
@DubboService
public class ShiftBookingApiServiceImpl extends AbstractApiService implements ShiftApiService {

    private final DoctorShiftRepository doctorShiftRepository;

    private final StaffingQueryPort staffingQueryPort;

    /**
     * 构造号源排班 Dubbo 门面实现。
     *
     * @param doctorShiftRepository
     *        号源排班仓储
     * @param staffingQueryPort
     *        科室医生查询端口
     */
    public ShiftBookingApiServiceImpl(DoctorShiftRepository doctorShiftRepository,
            StaffingQueryPort staffingQueryPort) {
        this.doctorShiftRepository = doctorShiftRepository;
        this.staffingQueryPort = staffingQueryPort;
    }

    @Override
    public ApiShiftBookingInfoResult findByShiftId(String shiftId) {
        LogUtils.interfaceLog("Dubbo 门面调用 ShiftApiService.findByShiftId shiftId={}", shiftId);
        return toResult(toInfo(requireShift(shiftId)));
    }

    @Override
    public void tryOccupy(String shiftId) {
        LogUtils.interfaceLog("Dubbo 门面调用 ShiftApiService.tryOccupy shiftId={}", shiftId);
        if (doctorShiftRepository.tryOccupy(shiftId)) {
            return;
        }
        DoctorShift shift = requireShift(shiftId);
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ShiftClosedException(shiftId);
        }
        throw new ShiftQuotaExhaustedException(shiftId);
    }

    @Override
    public void release(String shiftId) {
        LogUtils.interfaceLog("Dubbo 门面调用 ShiftApiService.release shiftId={}", shiftId);
        doctorShiftRepository.release(shiftId);
    }

    private DoctorShift requireShift(String shiftId) {
        return doctorShiftRepository.findById(new DoctorShiftId(shiftId))
                .orElseThrow(() -> new ShiftNotFoundException(shiftId));
    }

    private ShiftBookingInfo toInfo(DoctorShift shift) {
        StaffingDoctorInfo doctorInfo = staffingQueryPort.findDoctor(shift.getDoctorId()).orElse(null);
        String doctorName = doctorInfo == null ? null : doctorInfo.getName();
        String doctorTitle = doctorInfo == null ? null : doctorInfo.getTitle();
        String deptName = staffingQueryPort.findDepartmentName(shift.getDeptId()).orElse(null);
        return new ShiftBookingInfo(shift.getId().getValue(), shift.getDoctorId(), doctorName, doctorTitle,
                shift.getDeptId(), deptName, shift.getDate(), shift.getPeriod(), shift.getTimeRange(), shift.getFee(),
                shift.getTotalQuota(), shift.getBookedQuota(), shift.getStatus().name());
    }

    private ApiShiftBookingInfoResult toResult(ShiftBookingInfo info) {
        return new ApiShiftBookingInfoResult(info.getShiftId(), info.getDoctorId(), info.getDoctorName(),
                info.getDoctorTitle(), info.getDeptId(), info.getDeptName(), info.getDate(), info.getPeriod(),
                info.getTimeRange(), info.getFee(), info.getTotalQuota(), info.getBookedQuota(), info.getStatus());
    }

}
