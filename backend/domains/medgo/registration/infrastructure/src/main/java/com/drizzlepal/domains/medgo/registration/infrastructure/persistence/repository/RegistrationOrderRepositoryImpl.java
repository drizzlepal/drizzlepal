package com.drizzlepal.domains.medgo.registration.infrastructure.persistence.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrderDomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.registration.infrastructure.assembler.RegistrationOrderAssembler;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.dataobject.RegistrationOrderDO;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.mapper.RegistrationOrderMapper;

/** 挂号单仓储实现。 */
@Component
public class RegistrationOrderRepositoryImpl extends
        BaseMybatisPlusRepository<RegistrationOrderMapper, RegistrationOrderDO> implements RegistrationOrderRepositoryDomainRepository {

    private final RegistrationOrderAssembler assembler;

    /**
     * 构造挂号单仓储实现。
     *
     * @param mapper    挂号单 Mapper
     * @param assembler 挂号单装配器
     */
    public RegistrationOrderRepositoryImpl(RegistrationOrderMapper mapper, RegistrationOrderAssembler assembler) {
        super(mapper);
        this.assembler = assembler;
    }

    @Override
    public RegistrationOrderDomainAggregate save(RegistrationOrderDomainAggregate order) {
        RegistrationOrderDO dataObject = assembler.toDataObject(order);
        saveOrUpdate(dataObject);
        return assembler.toDomain(dataObject);
    }

    @Override
    public Optional<RegistrationOrderDomainAggregate> findById(RegistrationOrderIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public List<RegistrationOrderDomainAggregate> findByShiftIdAndStatusIn(String shiftId, List<RegistrationStatusDomainEnum> statuses) {
        QueryWrapper<RegistrationOrderDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("shift_id", shiftId);
        wrapper.in("status", statuses.stream().map(Enum::name).toList());
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

    @Override
    public PageResult<RegistrationOrderDomainAggregate> listBySession(String sessionId, Set<RegistrationStatusDomainEnum> statuses,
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
        Page<RegistrationOrderDO> result = mapper.selectPage(mpPage, wrapper);
        return new PageResult<>(result.getRecords().stream().map(this::toDomain).toList(), result.getTotal(), page,
                size);
    }

    @Override
    public PageResult<RegistrationOrderDomainAggregate> page(String keyword, RegistrationStatusDomainEnum status, String deptId,
            LocalDate dateFrom, int page, int size) {
        Page<RegistrationOrderDO> mpPage = new Page<>(page, size);
        QueryWrapper<RegistrationOrderDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(inner -> inner.like("serial_no", keyword).or().like("patient_name", keyword).or()
                    .like("patient_phone", keyword).or().like("doctor_name", keyword));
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
        Page<RegistrationOrderDO> result = mapper.selectPage(mpPage, wrapper);
        return new PageResult<>(result.getRecords().stream().map(this::toDomain).toList(), result.getTotal(), page,
                size);
    }

    private RegistrationOrderDomainAggregate toDomain(RegistrationOrderDO dataObject) {
        return assembler.toDomain(dataObject);
    }

}