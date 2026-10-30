package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.assembler.RiskRecordAssembler;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskBlacklistDO;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskBlacklistMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 黑名单仓储实现：MyBatis-Plus 直查，查询结果按 created_at 降序。
 */
@Repository
public class RiskBlacklistRepositoryImpl implements RiskBlacklistRepositoryDomainRepository {

    private final RiskBlacklistMapper mapper;

    public RiskBlacklistRepositoryImpl(RiskBlacklistMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskBlacklistDomainValueObj blacklist) {
        mapper.insert(RiskRecordAssembler.toDo(blacklist));
    }

    @Override
    public Optional<RiskBlacklistDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordAssembler::toRecord);
    }

    @Override
    public boolean exists(String type, String value) {
        LambdaQueryWrapper<RiskBlacklistDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskBlacklistDO::getType, type);
        wrapper.eq(RiskBlacklistDO::getValue, value);
        wrapper.eq(RiskBlacklistDO::getDeleted, false);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public PageResult<RiskBlacklistDomainValueObj> page(RiskBlacklistQueryDomainValueObj query) {
        Page<RiskBlacklistDO> page = new Page<>(query.page(), query.size());
        LambdaQueryWrapper<RiskBlacklistDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskBlacklistDO::getDeleted, false);
        if (query.type() != null && !query.type().isBlank()) {
            wrapper.eq(RiskBlacklistDO::getType, query.type());
        }
        if (query.value() != null && !query.value().isBlank()) {
            wrapper.like(RiskBlacklistDO::getValue, query.value());
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            wrapper.and(new Consumer<LambdaQueryWrapper<RiskBlacklistDO>>() {
                @Override
                public void accept(LambdaQueryWrapper<RiskBlacklistDO> w) {
                    w.like(RiskBlacklistDO::getType, query.keyword()).or()
                            .like(RiskBlacklistDO::getValue, query.keyword()).or()
                            .like(RiskBlacklistDO::getReason, query.keyword());
                }
            });
        }
        wrapper.orderByDesc(RiskBlacklistDO::getCreatedAt);
        IPage<RiskBlacklistDO> iPage = mapper.selectPage(page, wrapper);
        List<RiskBlacklistDomainValueObj> records = RiskRecordAssembler.toBlacklistRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public void delete(String id) {
        mapper.deleteById(id);
    }
}
