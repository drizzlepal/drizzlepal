package com.drizzlepal.domains.port.infrastructure.persistence.repository;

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
import com.drizzlepal.domains.port.infrastructure.assembler.PortAssembler;
import com.drizzlepal.domains.port.infrastructure.persistence.dataobject.PortDO;
import com.drizzlepal.domains.port.infrastructure.persistence.mapper.PortMapper;

/** 端口仓储实现。 */
@Repository
public class PortRepositoryImpl extends BaseMybatisPlusRepository<PortMapper, PortDO> implements PortRepositoryDomainRepository {

    private final PortAssembler assembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造端口仓储实现。
     *
     * @param mapper               端口 Mapper
     * @param assembler            端口装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public PortRepositoryImpl(PortMapper mapper, PortAssembler assembler, TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public PortDomainAggregate save(PortDomainAggregate port) {
        PortDO dataObject = assembler.toDataObject(port);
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
    public PageResult<PortDomainAggregate> page(Pageable pageable, String keyword, PortTypeDomainEnum type, PortCategoryDomainEnum category,
            Boolean enabled) {
        Page<PortDO> page = new Page<>(pageable.getPage(), pageable.getSize());
        LambdaQueryWrapper<PortDO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(PortDO::getName, keyword);
        }
        if (type != null) {
            wrapper.eq(PortDO::getType, type.name());
        }
        if (category != null) {
            wrapper.eq(PortDO::getCategory, category.name());
        }
        if (enabled != null) {
            wrapper.eq(PortDO::getEnabled, enabled);
        }
        wrapper.eq(PortDO::getDeleted, Boolean.FALSE).orderByDesc(PortDO::getCreatedAt);
        Page<PortDO> result = mapper.selectPage(page, wrapper);
        return new PageResult<>(result.getRecords().stream().map(assembler::toDomain).toList(), result.getTotal(),
                pageable.getPage(), pageable.getSize());
    }

    @Override
    public boolean existsByNameAndIdNot(String name, PortIdDomainValueObj id) {
        LambdaQueryWrapper<PortDO> wrapper = new LambdaQueryWrapper<PortDO>().eq(PortDO::getName, name)
                .eq(PortDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(PortDO::getId, id.getValue());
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
            PortDO dataObject = new PortDO();
            dataObject.setId(port.getId().getValue());
            dataObject.setDeletedBy(port.getDeletedBy());
            dataObject.setDeletedAt(port.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(PortDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(PortDO existed, PortDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

    @Override
    public boolean existsByCode(String code) {
        LambdaQueryWrapper<PortDO> wrapper = new LambdaQueryWrapper<PortDO>().eq(PortDO::getCode, code)
                .eq(PortDO::getDeleted, Boolean.FALSE);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<PortDomainAggregate> findByCategory(PortCategoryDomainEnum category) {
        LambdaQueryWrapper<PortDO> wrapper = new LambdaQueryWrapper<PortDO>().eq(PortDO::getCategory, category.name())
                .eq(PortDO::getDeleted, Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

    @Override
    public Optional<PortDomainAggregate> findByCode(String code) {
        LambdaQueryWrapper<PortDO> wrapper = new LambdaQueryWrapper<PortDO>().eq(PortDO::getCode, code)
                .eq(PortDO::getDeleted, Boolean.FALSE);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(assembler::toDomain);
    }

    @Override
    public List<PortDomainAggregate> findAll() {
        LambdaQueryWrapper<PortDO> wrapper = new LambdaQueryWrapper<PortDO>().eq(PortDO::getDeleted, Boolean.FALSE)
                .orderByDesc(PortDO::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

}