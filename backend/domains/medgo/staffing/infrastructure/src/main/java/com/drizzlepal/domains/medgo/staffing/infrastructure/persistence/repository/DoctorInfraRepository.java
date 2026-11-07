package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DoctorInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorInfraDataObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DoctorInfraMapper;

/** 医生仓储实现。 */
@Component
public class DoctorInfraRepository extends BaseMybatisPlusRepository<DoctorInfraMapper, DoctorInfraDataObj>
        implements DoctorRepositoryDomainRepository, InfrastructureRepository {

/**
 * 医生装配器
 */
    private final DoctorInfraAssembler assembler;

/**
 * 令牌上下文提供者
 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造医生仓储实现。
     *
     * @param mapper               医生 Mapper
     * @param assembler            医生装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public DoctorInfraRepository(DoctorInfraMapper mapper, DoctorInfraAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public DoctorDomainAggregate save(DoctorDomainAggregate doctor) {
        DoctorInfraDataObj dataObject = assembler.toDataObject(doctor);
        saveOrUpdate(dataObject);
        return assembler.toDomain(dataObject);
    }

    @Override
    public Optional<DoctorDomainAggregate> findById(DoctorIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public void deleteById(DoctorIdDomainValueObj id) {
        findActiveById(id.getValue()).ifPresent(this::softDeleteById);
    }

    @Override
    protected void beforeCreate(DoctorInfraDataObj current, java.time.LocalDateTime now) {
        current.setCreatedBy(operatorId());
    }

    @Override
    protected void beforeUpdate(DoctorInfraDataObj existed, DoctorInfraDataObj current, java.time.LocalDateTime now) {
        current.setUpdatedBy(operatorId());
    }

    private String operatorId() {
        return tokenContextProvider.getUserId().orElseGet(() -> null);
    }

}