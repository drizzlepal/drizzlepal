package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatus;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.assembler.DoctorShiftAssembler;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftDO;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.mapper.DoctorShiftMapper;

/** 号源排班仓储实现。 */
@Component
public class DoctorShiftRepositoryImpl extends BaseMybatisPlusRepository<DoctorShiftMapper, DoctorShiftDO>
        implements DoctorShiftRepository {

    private final DoctorShiftAssembler assembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造号源排班仓储实现。
     *
     * @param mapper
     *        号源排班 Mapper
     * @param assembler
     *        号源排班装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public DoctorShiftRepositoryImpl(DoctorShiftMapper mapper, DoctorShiftAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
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

}