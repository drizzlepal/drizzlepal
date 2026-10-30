package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogDO;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.OperationLogMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 操作审计记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class OperationAuditRecordRepositoryImpl implements OperationAuditRecordRepositoryDomainRepository {

    private static final int BATCH_INSERT_SIZE = 200;

    private final OperationLogMapper mapper;

    /**
     * 构造仓储实现。
     *
     * @param mapper 操作日志 Mapper
     */
    public OperationAuditRecordRepositoryImpl(OperationLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void saveAll(List<OperationAuditRecordDomainValueObj> records) {
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            records.subList(from, Math.min(from + BATCH_INSERT_SIZE, records.size()))
                    .forEach(record -> mapper.insert(AuditRecordAssembler.toDo(record)));
        }
    }

    @Override
    public Optional<OperationAuditRecordDomainValueObj> findById(OperationAuditIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordAssembler::toRecord);
    }

    @Override
    public PageResult<OperationAuditRecordDomainValueObj> page(OperationLogQueryDomainValueObj query) {
        Page<OperationLogDO> page = new Page<>(query.page(), query.size());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordAssembler.toOperationRecords(page.getRecords()), page.getTotal(),
                query.page(), query.size());
    }

    @Override
    public List<OperationAuditRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<OperationLogDO> wrapper = new LambdaQueryWrapper<OperationLogDO>()
                .eq(OperationLogDO::getTraceId, traceId).ge(from != null, OperationLogDO::getOccurredAt, from)
                .le(to != null, OperationLogDO::getOccurredAt, to).orderByAsc(OperationLogDO::getOccurredAt);
        return AuditRecordAssembler.toOperationRecords(mapper.selectList(wrapper));
    }

    @Override
    public Map<String, Long> countByResultSince(LocalDateTime since) {
        return mapper
                .selectMaps(new QueryWrapper<OperationLogDO>().select("result", "count(*) as cnt")
                        .ge("occurred_at", since).groupBy("result"))
                .stream().collect(Collectors.toMap(row -> String.valueOf(row.get("result")),
                        row -> ((Number) row.get("cnt")).longValue()));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(new LambdaQueryWrapper<OperationLogDO>().lt(OperationLogDO::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<OperationLogDO> toWrapper(OperationLogQueryDomainValueObj query) {
        LambdaQueryWrapper<OperationLogDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.timeFrom() != null, OperationLogDO::getOccurredAt, query.timeFrom());
        wrapper.le(query.timeTo() != null, OperationLogDO::getOccurredAt, query.timeTo());
        wrapper.eq(hasText(query.userId()), OperationLogDO::getUserId, query.userId());
        wrapper.eq(hasText(query.module()), OperationLogDO::getModule, query.module());
        wrapper.eq(hasText(query.action()), OperationLogDO::getAction, query.action());
        wrapper.eq(hasText(query.result()), OperationLogDO::getResult, query.result());
        wrapper.eq(hasText(query.traceId()), OperationLogDO::getTraceId, query.traceId());
        if (hasText(query.keyword())) {
            String keyword = query.keyword();
            wrapper.and(likeAny(keyword));
        }
        wrapper.orderByDesc(OperationLogDO::getOccurredAt);
        return wrapper;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private Consumer<LambdaQueryWrapper<OperationLogDO>> likeAny(String keyword) {
        return wrapper -> wrapper.like(OperationLogDO::getPath, keyword).or().like(OperationLogDO::getUsername, keyword)
                .or().like(OperationLogDO::getModule, keyword).or().like(OperationLogDO::getAction, keyword);
    }
}
