package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.assembler.RiskRecordInfraAssembler;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskBlacklistInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskBlacklistInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 黑名单仓储实现：MyBatis-Plus 直查，查询结果按 created_at 降序。
 */
@Repository
public class RiskBlacklistInfraRepository implements RiskBlacklistRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 黑名单数据访问映射器。
     */
    private final RiskBlacklistInfraMapper mapper;

    /** 构造黑名单仓储实现：MyBatis-Plus 直查，查询结果按 created_at 降序。 */
    public RiskBlacklistInfraRepository(RiskBlacklistInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskBlacklistDomainValueObj blacklist) {
        mapper.insert(RiskRecordInfraAssembler.toDo(blacklist));
    }

    @Override
    public Optional<RiskBlacklistDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordInfraAssembler::toRecord);
    }

    @Override
    public boolean exists(String type, String value) {
        LambdaQueryWrapper<RiskBlacklistInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskBlacklistInfraDataObj::getType, type);
        wrapper.eq(RiskBlacklistInfraDataObj::getValue, value);
        wrapper.eq(RiskBlacklistInfraDataObj::getDeleted, false);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public PageResult<RiskBlacklistDomainValueObj> page(RiskBlacklistQueryDomainValueObj query) {
        Page<RiskBlacklistInfraDataObj> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<RiskBlacklistInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskBlacklistInfraDataObj::getDeleted, false);
        if (query.getType() != null && !query.getType().isBlank()) {
            wrapper.eq(RiskBlacklistInfraDataObj::getType, query.getType());
        }
        if (query.getValue() != null && !query.getValue().isBlank()) {
            wrapper.like(RiskBlacklistInfraDataObj::getValue, query.getValue());
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.and(w -> {
                w.like(RiskBlacklistInfraDataObj::getType, query.getKeyword()).or()
                        .like(RiskBlacklistInfraDataObj::getValue, query.getKeyword()).or()
                        .like(RiskBlacklistInfraDataObj::getReason, query.getKeyword());
            });
        }
        wrapper.orderByDesc(RiskBlacklistInfraDataObj::getCreatedAt);
        IPage<RiskBlacklistInfraDataObj> iPage = mapper.selectPage(page, wrapper);
        List<RiskBlacklistDomainValueObj> records = RiskRecordInfraAssembler.toBlacklistRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public void delete(String id) {
        mapper.deleteById(id);
    }
}
