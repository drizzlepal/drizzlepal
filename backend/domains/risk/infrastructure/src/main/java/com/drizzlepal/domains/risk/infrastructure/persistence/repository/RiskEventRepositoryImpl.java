package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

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
import com.drizzlepal.domains.risk.infrastructure.assembler.RiskRecordAssembler;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskEventDO;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskEventMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 风险事件仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 降序。
 */
@Repository
public class RiskEventRepositoryImpl implements RiskEventRepositoryDomainRepository {

    private final RiskEventMapper mapper;

    public RiskEventRepositoryImpl(RiskEventMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(RiskEventDomainValueObj event) {
        mapper.insert(RiskRecordAssembler.toDo(event));
    }

    @Override
    public Optional<RiskEventDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(RiskRecordAssembler::toRecord);
    }

    @Override
    public PageResult<RiskEventDomainValueObj> page(RiskEventQueryDomainValueObj query) {
        Page<RiskEventDO> page = new Page<>(query.page(), query.size());
        LambdaQueryWrapper<RiskEventDO> wrapper = new LambdaQueryWrapper<>();
        if (query.timeFrom() != null) {
            wrapper.ge(RiskEventDO::getOccurredAt, query.timeFrom());
        }
        if (query.timeTo() != null) {
            wrapper.le(RiskEventDO::getOccurredAt, query.timeTo());
        }
        if (query.scene() != null && !query.scene().isBlank()) {
            wrapper.eq(RiskEventDO::getScene, query.scene());
        }
        if (query.riskLevel() != null && !query.riskLevel().isBlank()) {
            wrapper.eq(RiskEventDO::getRiskLevel, query.riskLevel());
        }
        if (query.decision() != null && !query.decision().isBlank()) {
            wrapper.eq(RiskEventDO::getDecision, query.decision());
        }
        if (query.userId() != null && !query.userId().isBlank()) {
            wrapper.eq(RiskEventDO::getUserId, query.userId());
        }
        if (query.identifier() != null && !query.identifier().isBlank()) {
            wrapper.like(RiskEventDO::getIdentifier, query.identifier());
        }
        if (query.traceId() != null && !query.traceId().isBlank()) {
            wrapper.eq(RiskEventDO::getTraceId, query.traceId());
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            wrapper.and(new Consumer<LambdaQueryWrapper<RiskEventDO>>() {
                @Override
                public void accept(LambdaQueryWrapper<RiskEventDO> w) {
                    w.like(RiskEventDO::getIdentifier, query.keyword()).or().like(RiskEventDO::getMessage,
                            query.keyword());
                }
            });
        }
        wrapper.orderByDesc(RiskEventDO::getOccurredAt);
        IPage<RiskEventDO> iPage = mapper.selectPage(page, wrapper);
        List<RiskEventDomainValueObj> records = RiskRecordAssembler.toEventRecords(iPage.getRecords());
        return new PageResult<>(records, iPage.getTotal(), (int) iPage.getCurrent(), (int) iPage.getSize());
    }

    @Override
    public List<RiskEventDomainValueObj> findByTraceId(String traceId) {
        LambdaQueryWrapper<RiskEventDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RiskEventDO::getTraceId, traceId);
        wrapper.orderByAsc(RiskEventDO::getOccurredAt);
        List<RiskEventDO> list = mapper.selectList(wrapper);
        return RiskRecordAssembler.toEventRecords(list);
    }

    @Override
    public Map<String, Long> countByLevelSince(LocalDateTime since) {
        // 使用 selectMaps 分组计数（MyBatis-Plus 原生分组查询需自定义 SQL，此处简化为查询后内存聚合）
        LambdaQueryWrapper<RiskEventDO> wrapper = new LambdaQueryWrapper<>();
        if (since != null) {
            wrapper.ge(RiskEventDO::getOccurredAt, since);
        }
        List<RiskEventDO> list = mapper.selectList(wrapper);
        return list.stream().collect(Collectors.groupingBy(RiskEventDO::getRiskLevel, Collectors.counting()));
    }

    @Override
    public Map<String, Long> countByDecisionSince(LocalDateTime since) {
        LambdaQueryWrapper<RiskEventDO> wrapper = new LambdaQueryWrapper<>();
        if (since != null) {
            wrapper.ge(RiskEventDO::getOccurredAt, since);
        }
        List<RiskEventDO> list = mapper.selectList(wrapper);
        return list.stream().collect(Collectors.groupingBy(RiskEventDO::getDecision, Collectors.counting()));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        // 物理删除：实际生产中应谨慎，此处仅标记 deleted=true 避免误删
        LambdaQueryWrapper<RiskEventDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(RiskEventDO::getOccurredAt, threshold);
        return mapper.delete(wrapper);
    }
}
