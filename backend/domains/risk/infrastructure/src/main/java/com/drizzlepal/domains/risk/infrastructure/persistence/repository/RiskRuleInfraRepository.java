package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.assembler.RiskRecordInfraAssembler;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskRuleInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskRuleInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 风控规则仓储实现：MyBatis-Plus 直查，查询结果按 priority 升序、created_at 降序。
 */
@Repository
public class RiskRuleInfraRepository implements RiskRuleRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 风控规则数据访问映射器
     */
    private final RiskRuleInfraMapper mapper;

    /** 构造风控规则仓储实现：MyBatis-Plus 直查，查询结果按 priority 升序、created_at 降序。 */
    public RiskRuleInfraRepository(RiskRuleInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskRuleDomainValueObj rule) {
        mapper.insert(RiskRecordInfraAssembler.toDo(rule));
    }

    @Override
    public Optional<RiskRuleDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordInfraAssembler::toRecord);
    }

    @Override
    public Optional<RiskRuleDomainValueObj> findByCode(String code) {
        LambdaQueryWrapper<RiskRuleInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskRuleInfraDataObj::getCode, code);
        wrapper.eq(RiskRuleInfraDataObj::getDeleted, false);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(RiskRecordInfraAssembler::toRecord);
    }

    @Override
    public PageResult<RiskRuleDomainValueObj> page(RiskRuleQueryDomainValueObj query) {
        Page<RiskRuleInfraDataObj> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<RiskRuleInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskRuleInfraDataObj::getDeleted, false);
        if (query.getCode() != null && !query.getCode().isBlank()) {
            wrapper.eq(RiskRuleInfraDataObj::getCode, query.getCode());
        }
        if (query.getName() != null && !query.getName().isBlank()) {
            wrapper.like(RiskRuleInfraDataObj::getName, query.getName());
        }
        if (query.getScene() != null && !query.getScene().isBlank()) {
            wrapper.eq(RiskRuleInfraDataObj::getScene, query.getScene());
        }
        if (query.getStatus() != null && !query.getStatus().isBlank()) {
            wrapper.eq(RiskRuleInfraDataObj::getStatus, query.getStatus());
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.and(w -> {
                w.like(RiskRuleInfraDataObj::getCode, query.getKeyword()).or().like(RiskRuleInfraDataObj::getName,
                        query.getKeyword());
            });
        }
        wrapper.orderByAsc(RiskRuleInfraDataObj::getPriority);
        wrapper.orderByDesc(RiskRuleInfraDataObj::getCreatedAt);
        IPage<RiskRuleInfraDataObj> iPage = mapper.selectPage(page, wrapper);
        List<RiskRuleDomainValueObj> records = RiskRecordInfraAssembler.toRuleRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public void update(RiskRuleDomainValueObj rule) {
        mapper.updateById(RiskRecordInfraAssembler.toDo(rule));
    }

    @Override
    public void delete(String id) {
        mapper.deleteById(id);
    }

    @Override
    public long countByScene(String scene) {
        LambdaQueryWrapper<RiskRuleInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskRuleInfraDataObj::getDeleted, false);
        if (scene != null && !scene.isBlank()) {
            wrapper.eq(RiskRuleInfraDataObj::getScene, scene);
        }
        return mapper.selectCount(wrapper);
    }
}
