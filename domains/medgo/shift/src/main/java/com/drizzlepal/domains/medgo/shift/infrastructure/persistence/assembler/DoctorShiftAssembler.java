package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatus;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftDO;

/** 号源排班装配器。 */
@Component
public class DoctorShiftAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        号源排班数据对象
     * @return 号源排班领域聚合，入参为空时返回 null
     */
    public DoctorShift toDomain(DoctorShiftDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        DoctorShift shift = new DoctorShift(new DoctorShiftId(dataObject.getId()), dataObject.getDoctorId(),
                dataObject.getDeptId(), dataObject.getShiftDate(), parsePeriod(dataObject.getPeriod()),
                dataObject.getTimeRange(), dataObject.getFee(), dataObject.getTotalQuota() == null ? 0
                        : dataObject.getTotalQuota());
        shift.restore(dataObject.getBookedQuota() == null ? 0 : dataObject.getBookedQuota(),
                parseStatus(dataObject.getStatus()));
        shift.setCreatedBy(dataObject.getCreatedBy());
        shift.setUpdatedBy(dataObject.getUpdatedBy());
        shift.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        shift.setDeletedBy(dataObject.getDeletedBy());
        shift.setCreatedAt(dataObject.getCreatedAt());
        shift.setUpdatedAt(dataObject.getUpdatedAt());
        shift.setDeletedAt(dataObject.getDeletedAt());
        return shift;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param shift
     *        号源排班领域聚合
     * @return 号源排班数据对象
     */
    public DoctorShiftDO toDataObject(DoctorShift shift) {
        DoctorShiftDO dataObject = new DoctorShiftDO();
        dataObject.setId(shift.getId().getValue());
        dataObject.setDoctorId(shift.getDoctorId());
        dataObject.setDeptId(shift.getDeptId());
        dataObject.setShiftDate(shift.getDate());
        dataObject.setPeriod(shift.getPeriod().name());
        dataObject.setTimeRange(shift.getTimeRange());
        dataObject.setFee(shift.getFee());
        dataObject.setTotalQuota(shift.getTotalQuota());
        dataObject.setBookedQuota(shift.getBookedQuota());
        dataObject.setStatus(shift.getStatus().name());
        return dataObject;
    }

    private SlotPeriod parsePeriod(String value) {
        if (value == null || value.isBlank()) {
            return SlotPeriod.MORNING;
        }
        try {
            return SlotPeriod.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return SlotPeriod.MORNING;
        }
    }

    private ShiftStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return ShiftStatus.OPEN;
        }
        try {
            return ShiftStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return ShiftStatus.OPEN;
        }
    }

}