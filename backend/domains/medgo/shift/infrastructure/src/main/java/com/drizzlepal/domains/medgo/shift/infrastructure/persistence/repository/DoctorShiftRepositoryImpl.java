package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.repository;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatus;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.shift.infrastructure.assembler.DoctorShiftAssembler;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftDO;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.mapper.DoctorShiftMapper;

/** 号源排班仓储实现。 */
@Component
public class DoctorShiftRepositoryImpl extends BaseMybatisPlusRepository<DoctorShiftMapper, DoctorShiftDO>
        implements DoctorShiftRepository {

    private final DoctorShiftAssembler assembler;

    private final TokenContextProvider tokenContextProvider;

    private final StaffingQueryPort staffingQueryPort;

    public DoctorShiftRepositoryImpl(DoctorShiftMapper mapper, DoctorShiftAssembler assembler,
            TokenContextProvider tokenContextProvider, StaffingQueryPort staffingQueryPort) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
        this.staffingQueryPort = staffingQueryPort;
    }

    @Override
    public DoctorShift save(DoctorShift shift) {
        DoctorShiftDO dataObject = assembler.toDataObject(shift);
        saveOrUpdate(dataObject);
        return assembler.toDomain(dataObject);
    }

    @Override
    public Optional<DoctorShift> findById(DoctorShiftId id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public void deleteById(DoctorShiftId id) {
        findActiveById(id.getValue()).ifPresent(this::softDeleteById);
    }

    @Override
    public List<DoctorShift> findByDoctorIdAndDate(String doctorId, LocalDate date) {
        QueryWrapper<DoctorShiftDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("doctor_id", doctorId);
        wrapper.eq("shift_date", date);
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

    @Override
    public boolean existsByDoctorIdAndDateAndPeriod(String doctorId, LocalDate date, SlotPeriod period) {
        QueryWrapper<DoctorShiftDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("doctor_id", doctorId);
        wrapper.eq("shift_date", date);
        wrapper.eq("period", period.name());
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean tryOccupy(String shiftId) {
        UpdateWrapper<DoctorShiftDO> wrapper = new UpdateWrapper<>();
        wrapper.setSql("booked_quota = booked_quota + 1");
        wrapper.eq("id", shiftId);
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("status", ShiftStatus.OPEN.name());
        wrapper.apply("booked_quota < total_quota");
        return mapper.update(null, wrapper) == 1;
    }

    @Override
    public void release(String shiftId) {
        UpdateWrapper<DoctorShiftDO> wrapper = new UpdateWrapper<>();
        wrapper.setSql("booked_quota = GREATEST(booked_quota - 1, 0)");
        wrapper.eq("id", shiftId);
        wrapper.eq("deleted", Boolean.FALSE);
        mapper.update(null, wrapper);
    }

    @Override
    protected void beforeCreate(DoctorShiftDO current, java.time.LocalDateTime now) {
        current.setCreatedBy(operatorId());
    }

    @Override
    protected void beforeUpdate(DoctorShiftDO existed, DoctorShiftDO current, java.time.LocalDateTime now) {
        current.setUpdatedBy(operatorId());
    }

    private String operatorId() {
        return tokenContextProvider.getUserId().orElse(null);
    }

    @Override
    public PageResult<DoctorShift> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size) {
        Page<DoctorShiftDO> mpPage = new Page<>(page, size);
        QueryWrapper<DoctorShiftDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (doctorId != null && !doctorId.isBlank()) {
            wrapper.eq("doctor_id", doctorId);
        }
        if (deptId != null && !deptId.isBlank()) {
            wrapper.eq("dept_id", deptId);
        }
        if (dateFrom != null) {
            wrapper.ge("shift_date", dateFrom);
        }
        if (dateTo != null) {
            wrapper.le("shift_date", dateTo);
        }
        wrapper.orderByAsc("shift_date");
        wrapper.orderByAsc("period");
        Page<DoctorShiftDO> result = mapper.selectPage(mpPage, wrapper);
        return new PageResult<DoctorShift>(toDomains(result.getRecords()), result.getTotal(), page, size);
    }

    private List<DoctorShift> toDomains(List<DoctorShiftDO> records) {
        Map<String, String> doctorIndex = new LinkedHashMap<>();
        Map<String, String> deptIndex = new LinkedHashMap<>();
        for (DoctorShiftDO record : records) {
            if (!doctorIndex.containsKey(record.getDoctorId())) {
                staffingQueryPort.findDoctor(record.getDoctorId())
                        .ifPresent(info -> doctorIndex.put(info.getId(), info.getName()));
            }
            if (!deptIndex.containsKey(record.getDeptId())) {
                staffingQueryPort.findDepartmentName(record.getDeptId())
                        .ifPresent(name -> deptIndex.put(record.getDeptId(), name));
            }
        }
        return records.stream().map(
                record -> toDomain(record, doctorIndex.get(record.getDoctorId()), deptIndex.get(record.getDeptId())))
                .toList();
    }

    private DoctorShift toDomain(DoctorShiftDO record, String doctorName, String deptName) {
        DoctorShift res = new DoctorShift(new DoctorShiftId(record.getId()), record.getDoctorId(), record.getDeptId(),
                record.getShiftDate(), SlotPeriod.valueOf(record.getPeriod()), record.getTimeRange(), record.getFee(),
                record.getTotalQuota());
        if (record.getBookedQuota() != null) {
            int booked = record.getBookedQuota();
            res.restore(booked, ShiftStatus.valueOf(record.getStatus()));
        }
        return res;
    }

}