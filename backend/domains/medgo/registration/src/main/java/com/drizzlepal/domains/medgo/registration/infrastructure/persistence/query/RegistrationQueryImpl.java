package com.drizzlepal.domains.medgo.registration.infrastructure.persistence.query;

import java.time.LocalDate;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.registration.application.RegistrationQueryService;
import com.drizzlepal.domains.medgo.registration.application.result.RegistrationResult;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.Gender;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.dataobject.RegistrationOrderDO;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.mapper.RegistrationOrderMapper;

/** 挂号单查询实现。 */
@Component
public class RegistrationQueryImpl implements RegistrationQueryService {

    private final RegistrationOrderMapper registrationOrderMapper;

    /**
     * 构造挂号单查询实现。
     *
     * @param registrationOrderMapper
     *        挂号单 Mapper
     */
    public RegistrationQueryImpl(RegistrationOrderMapper registrationOrderMapper) {
        this.registrationOrderMapper = registrationOrderMapper;
    }

    @Override
    public PageResult<RegistrationResult> listBySession(String sessionId, Set<RegistrationStatus> statuses,
            LocalDate dateFrom, int page, int size) {
        Page<RegistrationOrderDO> mpPage = new Page<>(page, size);
        QueryWrapper<RegistrationOrderDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("session_id", sessionId);
        if (statuses != null && !statuses.isEmpty()) {
            wrapper.in("status", statuses.stream().map(Enum::name).toList());
        }
        if (dateFrom != null) {
            wrapper.ge("shift_date", dateFrom);
        }
        wrapper.orderByDesc("created_at");
        Page<RegistrationOrderDO> result = registrationOrderMapper.selectPage(mpPage, wrapper);
        return new PageResult<>(result.getRecords().stream().map(this::toResult).toList(), result.getTotal(), page,
                size);
    }

    @Override
    public PageResult<RegistrationResult> page(String keyword, RegistrationStatus status, String deptId,
            LocalDate dateFrom, int page, int size) {
        Page<RegistrationOrderDO> mpPage = new Page<>(page, size);
        QueryWrapper<RegistrationOrderDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(inner -> inner.like("serial_no", keyword).or().like("patient_name", keyword)
                    .or().like("patient_phone", keyword).or().like("doctor_name", keyword));
        }
        if (status != null) {
            wrapper.eq("status", status.name());
        }
        if (deptId != null && !deptId.isBlank()) {
            wrapper.eq("dept_id", deptId);
        }
        if (dateFrom != null) {
            wrapper.ge("shift_date", dateFrom);
        }
        wrapper.orderByDesc("created_at");
        Page<RegistrationOrderDO> result = registrationOrderMapper.selectPage(mpPage, wrapper);
        return new PageResult<>(result.getRecords().stream().map(this::toResult).toList(), result.getTotal(), page,
                size);
    }

    private RegistrationResult toResult(RegistrationOrderDO dataObject) {
        return new RegistrationResult(dataObject.getId(), dataObject.getSerialNo(), dataObject.getSessionId(),
                dataObject.getPatientName(), dataObject.getPatientPhone(), dataObject.getPatientIdCard(),
                parseGender(dataObject.getGender()), dataObject.getDeptId(), dataObject.getDeptName(),
                dataObject.getDoctorId(), dataObject.getDoctorName(), dataObject.getDoctorTitle(),
                dataObject.getShiftId(), dataObject.getShiftDate(), parsePeriod(dataObject.getPeriod()),
                dataObject.getFee(), dataObject.getStatus(), dataObject.getPayChannel(), dataObject.getRemark(),
                dataObject.getCreatedAt(), dataObject.getPaidAt(), dataObject.getCancelledAt());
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

}