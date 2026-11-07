package com.drizzlepal.domains.port.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;
import com.drizzlepal.domains.port.domain.repository.PortRepositoryDomainRepository;
import com.drizzlepal.domains.port.infrastructure.assembler.PortInfraAssembler;
import com.drizzlepal.domains.port.infrastructure.persistence.dataobject.PortInfraDataObj;
import com.drizzlepal.domains.port.infrastructure.persistence.mapper.PortInfraMapper;

/** 端口仓储实现。 */
@Repository
public class PortInfraRepository extends BaseMybatisPlusRepository<PortInfraMapper, PortInfraDataObj>
        implements PortRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 端口数据对象与领域模型的装配器。
     */
    private final PortInfraAssembler assembler;

    /**
     * 令牌上下文提供者，用于获取当前操作人。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造端口仓储实现。
     *
     * @param mapper               端口 Mapper
     * @param assembler            端口装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public PortInfraRepository(PortInfraMapper mapper, PortInfraAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public PortDomainAggregate save(PortDomainAggregate port) {
        PortInfraDataObj dataObject = assembler.toDataObject(port);
        saveOrUpdate(dataObject);
        port.setCreatedBy(dataObject.getCreatedBy());
        port.setUpdatedBy(dataObject.getUpdatedBy());
        port.setCreatedAt(dataObject.getCreatedAt());
        port.setUpdatedAt(dataObject.getUpdatedAt());
        return port;
    }

    @Override
    public Optional<PortDomainAggregate> findById(PortIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public PageResult<PortDomainAggregate> page(Pageable pageable, String keyword, PortTypeDomainEnum type,
            PortCategoryDomainEnum category, Boolean enabled) {
        Page<PortInfraDataObj> page = new Page<>(pageable.getPage(), pageable.getSize());
        LambdaQueryWrapper<PortInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(PortInfraDataObj::getName, keyword);
        }
        if (type != null) {
            wrapper.eq(PortInfraDataObj::getType, type.name());
        }
        if (category != null) {
            wrapper.eq(PortInfraDataObj::getCategory, category.name());
        }
        if (enabled != null) {
            wrapper.eq(PortInfraDataObj::getEnabled, enabled);
        }
        wrapper.eq(PortInfraDataObj::getDeleted, Boolean.FALSE).orderByDesc(PortInfraDataObj::getCreatedAt);
        Page<PortInfraDataObj> result = mapper.selectPage(page, wrapper);
        return new PageResult<>(result.getRecords().stream().map(assembler::toDomain).toList(), result.getTotal(),
                pageable.getPage(), pageable.getSize());
    }

    @Override
    public boolean existsByNameAndIdNot(String name, PortIdDomainValueObj id) {
        LambdaQueryWrapper<PortInfraDataObj> wrapper = new LambdaQueryWrapper<PortInfraDataObj>()
                .eq(PortInfraDataObj::getName, name).eq(PortInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(PortInfraDataObj::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    /**
     * 软删除端口。
     */
    @Override
    public void deleteById(PortIdDomainValueObj id) {
        findById(id).ifPresent(port -> {
            port.disable();
            PortInfraDataObj dataObject = new PortInfraDataObj();
            dataObject.setId(port.getId().getValue());
            dataObject.setDeletedBy(port.getDeletedBy());
            dataObject.setDeletedAt(port.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(PortInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(PortInfraDataObj existed, PortInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

    @Override
    public boolean existsByCode(String code) {
        LambdaQueryWrapper<PortInfraDataObj> wrapper = new LambdaQueryWrapper<PortInfraDataObj>()
                .eq(PortInfraDataObj::getCode, code).eq(PortInfraDataObj::getDeleted, Boolean.FALSE);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<PortDomainAggregate> findByCategory(PortCategoryDomainEnum category) {
        LambdaQueryWrapper<PortInfraDataObj> wrapper = new LambdaQueryWrapper<PortInfraDataObj>()
                .eq(PortInfraDataObj::getCategory, category.name()).eq(PortInfraDataObj::getDeleted, Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

    @Override
    public Optional<PortDomainAggregate> findByCode(String code) {
        LambdaQueryWrapper<PortInfraDataObj> wrapper = new LambdaQueryWrapper<PortInfraDataObj>()
                .eq(PortInfraDataObj::getCode, code).eq(PortInfraDataObj::getDeleted, Boolean.FALSE);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(assembler::toDomain);
    }

    @Override
    public List<PortDomainAggregate> findAll() {
        LambdaQueryWrapper<PortInfraDataObj> wrapper = new LambdaQueryWrapper<PortInfraDataObj>()
                .eq(PortInfraDataObj::getDeleted, Boolean.FALSE).orderByDesc(PortInfraDataObj::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

}