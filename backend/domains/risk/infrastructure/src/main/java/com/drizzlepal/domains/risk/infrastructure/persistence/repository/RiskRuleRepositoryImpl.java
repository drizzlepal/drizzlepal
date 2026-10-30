package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.assembler.RiskRecordAssembler;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskRuleDO;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskRuleMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 风控规则仓储实现：MyBatis-Plus 直查，查询结果按 priority 升序、created_at 降序。
 */
@Repository
public class RiskRuleRepositoryImpl implements RiskRuleRepositoryDomainRepository {

    private final RiskRuleMapper mapper;

    public RiskRuleRepositoryImpl(RiskRuleMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskRuleDomainValueObj rule) {
        mapper.insert(RiskRecordAssembler.toDo(rule));
    }

    @Override
    public Optional<RiskRuleDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordAssembler::toRecord);
    }

    @Override
    public Optional<RiskRuleDomainValueObj> findByCode(String code) {
        LambdaQueryWrapper<RiskRuleDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskRuleDO::getCode, code);
        wrapper.eq(RiskRuleDO::getDeleted, false);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(RiskRecordAssembler::toRecord);
    }

    @Override
    public PageResult<RiskRuleDomainValueObj> page(RiskRuleQueryDomainValueObj query) {
        Page<RiskRuleDO> page = new Page<>(query.page(), query.size());
        LambdaQueryWrapper<RiskRuleDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskRuleDO::getDeleted, false);
        if (query.code() != null && !query.code().isBlank()) {
            wrapper.eq(RiskRuleDO::getCode, query.code());
        }
        if (query.name() != null && !query.name().isBlank()) {
            wrapper.like(RiskRuleDO::getName, query.name());
        }
        if (query.scene() != null && !query.scene().isBlank()) {
            wrapper.eq(RiskRuleDO::getScene, query.scene());
        }
        if (query.status() != null && !query.status().isBlank()) {
            wrapper.eq(RiskRuleDO::getStatus, query.status());
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            wrapper.and(new Consumer<LambdaQueryWrapper<RiskRuleDO>>() {
                @Override
                public void accept(LambdaQueryWrapper<RiskRuleDO> w) {
                    w.like(RiskRuleDO::getCode, query.keyword()).or().like(RiskRuleDO::getName, query.keyword());
                }
            });
        }
        wrapper.orderByAsc(RiskRuleDO::getPriority);
        wrapper.orderByDesc(RiskRuleDO::getCreatedAt);
        IPage<RiskRuleDO> iPage = mapper.selectPage(page, wrapper);
        List<RiskRuleDomainValueObj> records = RiskRecordAssembler.toRuleRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public void update(RiskRuleDomainValueObj rule) {
        mapper.updateById(RiskRecordAssembler.toDo(rule));
    }

    @Override
    public void delete(String id) {
        mapper.deleteById(id);
    }

    @Override
    public long countByScene(String scene) {
        LambdaQueryWrapper<RiskRuleDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskRuleDO::getDeleted, false);
        if (scene != null && !scene.isBlank()) {
            wrapper.eq(RiskRuleDO::getScene, scene);
        }
        return mapper.selectCount(wrapper);
    }
}
