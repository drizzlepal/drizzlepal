package com.drizzlepal.domains.risk.infrastructure.persistence.repository;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.assembler.RiskRecordInfraAssembler;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskEventInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskEventInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 风险事件仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 降序。
 */
@Repository
public  class RiskEventInfraRepository implements RiskEventRepositoryDomainRepository, InfrastructureRepository {

    private final RiskEventInfraMapper mapper;

    public RiskEventInfraRepository (RiskEventInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskEventDomainValueObj event) {
        mapper.insert(RiskRecordInfraAssembler.toDo(event));
    }

    @Override
    public Optional<RiskEventDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordInfraAssembler::toRecord);
    }

    @Override
    public PageResult<RiskEventDomainValueObj> page(RiskEventQueryDomainValueObj query) {
        Page<RiskEventInfraDataObj> page = new Page<>(query.page(), query.size());
        LambdaQueryWrapper<RiskEventInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        if (query.timeFrom() != null) {
            wrapper.ge(RiskEventInfraDataObj::getOccurredAt, query.timeFrom());
        }
        if (query.timeTo() != null) {
            wrapper.le(RiskEventInfraDataObj::getOccurredAt, query.timeTo());
        }
        if (query.scene() != null && !query.scene().isBlank()) {
            wrapper.eq(RiskEventInfraDataObj::getScene, query.scene());
        }
        if (query.riskLevel() != null && !query.riskLevel().isBlank()) {
            wrapper.eq(RiskEventInfraDataObj::getRiskLevel, query.riskLevel());
        }
        if (query.decision() != null && !query.decision().isBlank()) {
            wrapper.eq(RiskEventInfraDataObj::getDecision, query.decision());
        }
        if (query.userId() != null && !query.userId().isBlank()) {
            wrapper.eq(RiskEventInfraDataObj::getUserId, query.userId());
        }
        if (query.identifier() != null && !query.identifier().isBlank()) {
            wrapper.like(RiskEventInfraDataObj::getIdentifier, query.identifier());
        }
        if (query.traceId() != null && !query.traceId().isBlank()) {
            wrapper.eq(RiskEventInfraDataObj::getTraceId, query.traceId());
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            wrapper.and(w -> {
                    w.like(RiskEventInfraDataObj::getIdentifier, query.keyword()).or().like(RiskEventInfraDataObj::getMessage,
                            query.keyword());
                });
        }
        wrapper.orderByDesc(RiskEventInfraDataObj::getOccurredAt);
        IPage<RiskEventInfraDataObj> iPage = mapper.selectPage(page, wrapper);
        List<RiskEventDomainValueObj> records = RiskRecordInfraAssembler.toEventRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public List<RiskEventDomainValueObj> findByTraceId(String traceId) {
        LambdaQueryWrapper<RiskEventInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskEventInfraDataObj::getTraceId, traceId);
        wrapper.orderByAsc(RiskEventInfraDataObj::getOccurredAt);
        List<RiskEventInfraDataObj> list = mapper.selectList(wrapper);
        return RiskRecordInfraAssembler.toEventRecords(list);
    }

    @Override
    public Map<String, Long> countByLevelSince(LocalDateTime since) {
        // 使用 selectMaps 分组计数（MyBatis-Plus 原生分组查询需自定义 SQL，此处简化为查询后内存聚合）
        LambdaQueryWrapper<RiskEventInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        if (since != null) {
            wrapper.ge(RiskEventInfraDataObj::getOccurredAt, since);
        }
        List<RiskEventInfraDataObj> list = mapper.selectList(wrapper);
        return list.stream().collect(Collectors.groupingBy(RiskEventInfraDataObj::getRiskLevel, Collectors.counting()));
    }

    @Override
    public Map<String, Long> countByDecisionSince(LocalDateTime since) {
        LambdaQueryWrapper<RiskEventInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        if (since != null) {
            wrapper.ge(RiskEventInfraDataObj::getOccurredAt, since);
        }
        List<RiskEventInfraDataObj> list = mapper.selectList(wrapper);
        return list.stream().collect(Collectors.groupingBy(RiskEventInfraDataObj::getDecision, Collectors.counting()));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        // 物理删除：实际生产中应谨慎，此处仅标记 deleted=true 避免误删
        LambdaQueryWrapper<RiskEventInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(RiskEventInfraDataObj::getOccurredAt, threshold);
        return mapper.delete(wrapper);
    }
}
