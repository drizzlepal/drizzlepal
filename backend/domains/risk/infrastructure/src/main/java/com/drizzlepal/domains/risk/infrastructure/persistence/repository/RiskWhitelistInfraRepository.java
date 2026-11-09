package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.assembler.RiskRecordInfraAssembler;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskWhitelistInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskWhitelistInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 白名单仓储实现：MyBatis-Plus 直查，查询结果按 created_at 降序。
 */
@Repository
public class RiskWhitelistInfraRepository implements RiskWhitelistRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 白名单数据访问映射器。
     */
    private final RiskWhitelistInfraMapper mapper;

    /** 构造白名单仓储实现：MyBatis-Plus 直查，查询结果按 created_at 降序。 */
    public RiskWhitelistInfraRepository(RiskWhitelistInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskWhitelistDomainValueObj whitelist) {
        mapper.insert(RiskRecordInfraAssembler.toDo(whitelist));
    }

    @Override
    public Optional<RiskWhitelistDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordInfraAssembler::toRecord);
    }

    @Override
    public boolean exists(String type, String value) {
        LambdaQueryWrapper<RiskWhitelistInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskWhitelistInfraDataObj::getType, type);
        wrapper.eq(RiskWhitelistInfraDataObj::getValue, value);
        wrapper.eq(RiskWhitelistInfraDataObj::getDeleted, false);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public PageResult<RiskWhitelistDomainValueObj> page(RiskWhitelistQueryDomainValueObj query) {
        Page<RiskWhitelistInfraDataObj> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<RiskWhitelistInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskWhitelistInfraDataObj::getDeleted, false);
        if (query.getType() != null && !query.getType().isBlank()) {
            wrapper.eq(RiskWhitelistInfraDataObj::getType, query.getType());
        }
        if (query.getValue() != null && !query.getValue().isBlank()) {
            wrapper.like(RiskWhitelistInfraDataObj::getValue, query.getValue());
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.and(w -> {
                w.like(RiskWhitelistInfraDataObj::getType, query.getKeyword()).or()
                        .like(RiskWhitelistInfraDataObj::getValue, query.getKeyword()).or()
                        .like(RiskWhitelistInfraDataObj::getReason, query.getKeyword());
            });
        }
        wrapper.orderByDesc(RiskWhitelistInfraDataObj::getCreatedAt);
        IPage<RiskWhitelistInfraDataObj> iPage = mapper.selectPage(page, wrapper);
        List<RiskWhitelistDomainValueObj> records = RiskRecordInfraAssembler.toWhitelistRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public void delete(String id) {
        mapper.deleteById(id);
    }
}
