package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.port;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfo;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedException;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatus;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;
import com.drizzlepal.domains.medgo.shift.domain.port.ShiftBookingPort;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfo;
import com.drizzlepal.domains.medgo.staffing.domain.port.StaffingQueryPort;

/** 号源预约端口实现。 */
@Component
public class ShiftBookingPortImpl implements ShiftBookingPort {

    private final DoctorShiftRepository doctorShiftRepository;

    private final StaffingQueryPort staffingQueryPort;

    /**
     * 构造号源预约端口实现。
     *
     * @param doctorShiftRepository
     *        号源排班仓储
     * @param staffingQueryPort
     *        科室与医生查询端口
     */
    public ShiftBookingPortImpl(DoctorShiftRepository doctorShiftRepository, StaffingQueryPort staffingQueryPort) {
        this.doctorShiftRepository = doctorShiftRepository;
        this.staffingQueryPort = staffingQueryPort;
    }

    @Override
    public ShiftBookingInfo findByShiftId(String shiftId) {
        DoctorShift shift = requireShift(shiftId);
        return toInfo(shift);
    }

    @Override
    public void tryOccupy(String shiftId) {
        if (doctorShiftRepository.tryOccupy(shiftId)) {
            return;
        }
        DoctorShift shift = doctorShiftRepository.findById(new DoctorShiftId(shiftId))
                .orElseThrow(() -> new ShiftNotFoundException(shiftId));
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ShiftClosedException(shiftId);
        }
        throw new ShiftQuotaExhaustedException(shiftId);
    }

    @Override
    public void release(String shiftId) {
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

}