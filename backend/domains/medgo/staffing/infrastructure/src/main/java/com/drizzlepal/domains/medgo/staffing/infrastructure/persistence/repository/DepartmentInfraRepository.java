package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DepartmentInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DepartmentInfraDataObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DepartmentInfraMapper;

/** 科室仓储实现。 */
@Component
public class DepartmentInfraRepository extends BaseMybatisPlusRepository<DepartmentInfraMapper, DepartmentInfraDataObj>
        implements DepartmentRepositoryDomainRepository, InfrastructureRepository {

/**
 * 科室装配器
 */
    private final DepartmentInfraAssembler assembler;

/**
 * 令牌上下文提供者
 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造科室仓储实现。
     *
     * @param mapper               科室 Mapper
     * @param assembler            科室装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public DepartmentInfraRepository(DepartmentInfraMapper mapper, DepartmentInfraAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public DepartmentDomainAggregate save(DepartmentDomainAggregate department) {
        DepartmentInfraDataObj dataObject = assembler.toDataObject(department);
        saveOrUpdate(dataObject);
        return assembler.toDomain(dataObject);
    }

    @Override
    public Optional<DepartmentDomainAggregate> findById(DepartmentIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public void deleteById(DepartmentIdDomainValueObj id) {
        findActiveById(id.getValue()).ifPresent(this::softDeleteById);
    }

    @Override
    public boolean existsByNameAndIdNot(String name, String id) {
        QueryWrapper<DepartmentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("name", name);
        if (id != null) {
            wrapper.ne("id", id);
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    protected void beforeCreate(DepartmentInfraDataObj current, java.time.LocalDateTime now) {
        current.setCreatedBy(operatorId());
    }

    @Override
    protected void beforeUpdate(DepartmentInfraDataObj existed, DepartmentInfraDataObj current,
            java.time.LocalDateTime now) {
        current.setUpdatedBy(operatorId());
    }

    private String operatorId() {
        return tokenContextProvider.getUserId().orElseGet(() -> null);
    }

    @Override
    public List<DepartmentDomainAggregate> listByIds(Set<String> deptIds) {
        return mapper
                .selectList(Wrappers.query(DepartmentInfraDataObj.class).in("id", deptIds).eq("deleted", Boolean.FALSE))
                .stream().map(assembler::toDomain).toList();
    }

}