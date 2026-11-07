package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shift.infrastructure.assembler.DoctorShiftInfraAssembler;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftInfraDataObj;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.mapper.DoctorShiftInfraMapper;

/** 号源排班仓储实现。 */
@Component
public class DoctorShiftInfraRepository
        extends BaseMybatisPlusRepository<DoctorShiftInfraMapper, DoctorShiftInfraDataObj>
        implements DoctorShiftRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 号源排班装配器
     */
    private final DoctorShiftInfraAssembler assembler;

    /**
     * 令牌上下文提供者
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 科室医生查询端口
     */
    private final StaffingQueryPortDomainPort staffingQueryPort;

    /**
     * 构造号源排班仓储实现。
     *
     * @param mapper             号源排班映射器
     * @param assembler          号源排班装配器
     * @param tokenContextProvider 令牌上下文提供者
     * @param staffingQueryPort  科室医生查询端口
     */
    public DoctorShiftInfraRepository(DoctorShiftInfraMapper mapper, DoctorShiftInfraAssembler assembler,
            TokenContextProvider tokenContextProvider, StaffingQueryPortDomainPort staffingQueryPort) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
        this.staffingQueryPort = staffingQueryPort;
    }

    @Override
    public DoctorShiftDomainAggregate save(DoctorShiftDomainAggregate shift) {
        DoctorShiftInfraDataObj dataObject = assembler.toDataObject(shift);
        saveOrUpdate(dataObject);
        return assembler.toDomain(dataObject);
    }

    @Override
    public Optional<DoctorShiftDomainAggregate> findById(DoctorShiftIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public void deleteById(DoctorShiftIdDomainValueObj id) {
        findActiveById(id.getValue()).ifPresent(this::softDeleteById);
    }

    @Override
    public List<DoctorShiftDomainAggregate> findByDoctorIdAndDate(String doctorId, LocalDate date) {
        QueryWrapper<DoctorShiftInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("doctor_id", doctorId);
        wrapper.eq("shift_date", date);
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

    @Override
    public boolean existsByDoctorIdAndDateAndPeriod(String doctorId, LocalDate date, SlotPeriodDomainEnum period) {
        QueryWrapper<DoctorShiftInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("doctor_id", doctorId);
        wrapper.eq("shift_date", date);
        wrapper.eq("period", period.name());
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean tryOccupy(String shiftId) {
        UpdateWrapper<DoctorShiftInfraDataObj> wrapper = new UpdateWrapper<>();
        wrapper.setSql("booked_quota = booked_quota + 1");
        wrapper.eq("id", shiftId);
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("status", ShiftStatusDomainEnum.OPEN.name());
        wrapper.apply("booked_quota < total_quota");
        return mapper.update(null, wrapper) == 1;
    }

    @Override
    public void release(String shiftId) {
        UpdateWrapper<DoctorShiftInfraDataObj> wrapper = new UpdateWrapper<>();
        wrapper.setSql("booked_quota = GREATEST(booked_quota - 1, 0)");
        wrapper.eq("id", shiftId);
        wrapper.eq("deleted", Boolean.FALSE);
        mapper.update(null, wrapper);
    }

    @Override
    protected void beforeCreate(DoctorShiftInfraDataObj current, java.time.LocalDateTime now) {
        current.setCreatedBy(operatorId());
    }

    @Override
    protected void beforeUpdate(DoctorShiftInfraDataObj existed, DoctorShiftInfraDataObj current,
            java.time.LocalDateTime now) {
        current.setUpdatedBy(operatorId());
    }

    private String operatorId() {
        return tokenContextProvider.getUserId().orElseGet(() -> null);
    }

    @Override
    public PageResult<DoctorShiftDomainAggregate> page(String doctorId, String deptId, LocalDate dateFrom,
            LocalDate dateTo, int page, int size) {
        Page<DoctorShiftInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<DoctorShiftInfraDataObj> wrapper = new QueryWrapper<>();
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
        Page<DoctorShiftInfraDataObj> result = mapper.selectPage(mpPage, wrapper);
        return new PageResult<DoctorShiftDomainAggregate>(toDomains(result.getRecords()), result.getTotal(), page,
                size);
    }

    private List<DoctorShiftDomainAggregate> toDomains(List<DoctorShiftInfraDataObj> records) {
        Map<String, String> doctorIndex = new LinkedHashMap<>();
        Map<String, String> deptIndex = new LinkedHashMap<>();
        for (DoctorShiftInfraDataObj record : records) {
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

    private DoctorShiftDomainAggregate toDomain(DoctorShiftInfraDataObj record, String doctorName, String deptName) {
        DoctorShiftDomainAggregate res = new DoctorShiftDomainAggregate(new DoctorShiftIdDomainValueObj(record.getId()),
                record.getDoctorId(), record.getDeptId(), record.getShiftDate(),
                SlotPeriodDomainEnum.valueOf(record.getPeriod()), record.getTimeRange(), record.getFee(),
                record.getTotalQuota());
        if (record.getBookedQuota() != null) {
            int booked = record.getBookedQuota();
            res.restore(booked, ShiftStatusDomainEnum.valueOf(record.getStatus()));
        }
        return res;
    }

}