package com.drizzlepal.domains.medgo.shift.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftInfraDataObj;

/** 号源排班装配器。 */
@Component
public class DoctorShiftInfraAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        号源排班数据对象
     * @return 号源排班领域聚合，入参为空时返回 null
     */
    public DoctorShiftDomainAggregate toDomain(DoctorShiftInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj(dataObject.getId()), dataObject.getDoctorId(), dataObject.getDeptId(),
                dataObject.getShiftDate(), parsePeriod(dataObject.getPeriod()), dataObject.getTimeRange(),
                dataObject.getFee(), dataObject.getTotalQuota() == null ? 0 : dataObject.getTotalQuota());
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
    public DoctorShiftInfraDataObj toDataObject(DoctorShiftDomainAggregate shift) {
        DoctorShiftInfraDataObj dataObject = new DoctorShiftInfraDataObj();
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

    private SlotPeriodDomainEnum parsePeriod(String value) {
        if (value == null || value.isBlank()) {
            return SlotPeriodDomainEnum.MORNING;
        }
        try {
            return SlotPeriodDomainEnum.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return SlotPeriodDomainEnum.MORNING;
        }
    }

    private ShiftStatusDomainEnum parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return ShiftStatusDomainEnum.OPEN;
        }
        try {
            return ShiftStatusDomainEnum.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return ShiftStatusDomainEnum.OPEN;
        }
    }

}