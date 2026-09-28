package com.drizzlepal.domains.medgo.registration.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrder;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderId;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.Gender;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.dataobject.RegistrationOrderDO;

/** 挂号单装配器。 */
@Component
public class RegistrationOrderAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        挂号单数据对象
     * @return 挂号单领域聚合，入参为空时返回 null
     */
    public RegistrationOrder toDomain(RegistrationOrderDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        RegistrationOrder order = new RegistrationOrder(new RegistrationOrderId(dataObject.getId()),
                dataObject.getSerialNo(), dataObject.getSessionId(), dataObject.getPatientName(),
                dataObject.getPatientPhone(), dataObject.getPatientIdCard(), parseGender(dataObject.getGender()),
                dataObject.getDeptId(), dataObject.getDeptName(), dataObject.getDoctorId(),
                dataObject.getDoctorName(), dataObject.getDoctorTitle(), dataObject.getShiftId(),
                dataObject.getShiftDate(), parsePeriod(dataObject.getPeriod()), dataObject.getFee(),
                dataObject.getRemark());
        order.restore(parseStatus(dataObject.getStatus()), dataObject.getPayChannel(), dataObject.getPaidAt(),
                dataObject.getCancelledAt());
        order.setCreatedBy(dataObject.getCreatedBy());
        order.setUpdatedBy(dataObject.getUpdatedBy());
        order.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        order.setDeletedBy(dataObject.getDeletedBy());
        order.setCreatedAt(dataObject.getCreatedAt());
        order.setUpdatedAt(dataObject.getUpdatedAt());
        order.setDeletedAt(dataObject.getDeletedAt());
        return order;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param order
     *        挂号单领域聚合
     * @return 挂号单数据对象
     */
    public RegistrationOrderDO toDataObject(RegistrationOrder order) {
        RegistrationOrderDO dataObject = new RegistrationOrderDO();
        dataObject.setId(order.getId().getValue());
        dataObject.setSerialNo(order.getSerialNo());
        dataObject.setSessionId(order.getSessionId());
        dataObject.setPatientName(order.getPatientName());
        dataObject.setPatientPhone(order.getPatientPhone());
        dataObject.setPatientIdCard(order.getPatientIdCard());
        dataObject.setGender(order.getGender() == null ? null : order.getGender().name());
        dataObject.setDeptId(order.getDeptId());
        dataObject.setDeptName(order.getDeptName());
        dataObject.setDoctorId(order.getDoctorId());
        dataObject.setDoctorName(order.getDoctorName());
        dataObject.setDoctorTitle(order.getDoctorTitle());
        dataObject.setShiftId(order.getShiftId());
        dataObject.setShiftDate(order.getShiftDate());
        dataObject.setPeriod(order.getPeriod() == null ? null : order.getPeriod().name());
        dataObject.setFee(order.getFee());
        dataObject.setStatus(order.getStatus().name());
        dataObject.setPayChannel(order.getPayChannel());
        dataObject.setRemark(order.getRemark());
        dataObject.setPaidAt(order.getPaidAt());
        dataObject.setCancelledAt(order.getCancelledAt());
        return dataObject;
    }

    private Gender parseGender(String value) {
        if (value == null || value.isBlank()) {
            return Gender.UNKNOWN;
        }
        try {
            return Gender.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return Gender.UNKNOWN;
        }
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

    private RegistrationStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return RegistrationStatus.PENDING;
        }
        try {
            return RegistrationStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return RegistrationStatus.PENDING;
        }
    }

}