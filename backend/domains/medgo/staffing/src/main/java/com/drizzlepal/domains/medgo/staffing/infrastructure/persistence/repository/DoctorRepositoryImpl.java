package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.repository;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Doctor;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorId;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepository;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.assembler.DoctorAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorDO;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DoctorMapper;

/** 医生仓储实现。 */
@Component
public class DoctorRepositoryImpl extends BaseMybatisPlusRepository<DoctorMapper, DoctorDO>
        implements DoctorRepository {

    private final DoctorAssembler assembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造医生仓储实现。
     *
     * @param mapper
     *        医生 Mapper
     * @param assembler
     *        医生装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public DoctorRepositoryImpl(DoctorMapper mapper, DoctorAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public Doctor save(Doctor doctor) {
        DoctorDO dataObject = assembler.toDataObject(doctor);
        saveOrUpdate(dataObject);
        return assembler.toDomain(dataObject);
    }

    @Override
    public Optional<Doctor> findById(DoctorId id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public void deleteById(DoctorId id) {
        findActiveById(id.getValue()).ifPresent(this::softDeleteById);
    }

    @Override
    protected void beforeCreate(DoctorDO current, java.time.LocalDateTime now) {
        current.setCreatedBy(operatorId());
    }

    @Override
    protected void beforeUpdate(DoctorDO existed, DoctorDO current, java.time.LocalDateTime now) {
        current.setUpdatedBy(operatorId());
    }

    private String operatorId() {
        return tokenContextProvider.getUserId().orElse(null);
    }

}