package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.risk.domain.model.RiskWhitelist;
import com.drizzlepal.domains.risk.domain.query.RiskWhitelistQuery;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepository;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskWhitelistDO;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskWhitelistMapper;
import com.drizzlepal.domains.risk.infrastructure.persistence.assembler.RiskRecordAssembler;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

/**
 * 白名单仓储实现：MyBatis-Plus 直查，查询结果按 created_at 降序。
 */
@Repository
public class RiskWhitelistRepositoryImpl implements RiskWhitelistRepository {

    private final RiskWhitelistMapper mapper;

    public RiskWhitelistRepositoryImpl(RiskWhitelistMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskWhitelist whitelist) {
        mapper.insert(RiskRecordAssembler.toDo(whitelist));
    }

    @Override
    public Optional<RiskWhitelist> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordAssembler::toRecord);
    }

    @Override
    public boolean exists(String type, String value) {
        LambdaQueryWrapper<RiskWhitelistDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskWhitelistDO::getType, type);
        wrapper.eq(RiskWhitelistDO::getValue, value);
        wrapper.eq(RiskWhitelistDO::getDeleted, false);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public PageResult<RiskWhitelist> page(RiskWhitelistQuery query) {
        Page<RiskWhitelistDO> page = new Page<>(query.page(), query.size());
        LambdaQueryWrapper<RiskWhitelistDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskWhitelistDO::getDeleted, false);
        if (query.type() != null && !query.type().isBlank()) {
            wrapper.eq(RiskWhitelistDO::getType, query.type());
        }
        if (query.value() != null && !query.value().isBlank()) {
            wrapper.like(RiskWhitelistDO::getValue, query.value());
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            wrapper.and(new Consumer<LambdaQueryWrapper<RiskWhitelistDO>>() {
                @Override
                public void accept(LambdaQueryWrapper<RiskWhitelistDO> w) {
                    w.like(RiskWhitelistDO::getType, query.keyword())
                            .or()
                            .like(RiskWhitelistDO::getValue, query.keyword())
                            .or()
                            .like(RiskWhitelistDO::getReason, query.keyword());
                }
            });
        }
        wrapper.orderByDesc(RiskWhitelistDO::getCreatedAt);
        IPage<RiskWhitelistDO> iPage = mapper.selectPage(page, wrapper);
        List<RiskWhitelist> records = RiskRecordAssembler.toWhitelistRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public void delete(String id) {
        mapper.deleteById(id);
    }
}
