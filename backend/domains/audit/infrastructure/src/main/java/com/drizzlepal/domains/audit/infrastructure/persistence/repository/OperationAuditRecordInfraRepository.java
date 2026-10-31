package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordInfraAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.OperationLogInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 操作审计记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class OperationAuditRecordInfraRepository
        implements
            OperationAuditRecordRepositoryDomainRepository,
            InfrastructureRepository {

    private static final int BATCH_INSERT_SIZE = 200;

    private final OperationLogInfraMapper mapper;

    /**
     * 构造仓储实现。
     *
     * @param mapper
     *        操作日志 Mapper
     */
    public OperationAuditRecordInfraRepository(OperationLogInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void saveAll(List<OperationAuditRecordDomainValueObj> records) {
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            records.subList(from, Math.min(from + BATCH_INSERT_SIZE, records.size()))
                    .forEach(record -> mapper.insert(AuditRecordInfraAssembler.toDo(record)));
        }
    }

    @Override
    public Optional<OperationAuditRecordDomainValueObj> findById(OperationAuditIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordInfraAssembler::toRecord);
    }

    @Override
    public PageResult<OperationAuditRecordDomainValueObj> page(OperationLogQueryDomainValueObj query) {
        Page<OperationLogInfraDataObj> page = new Page<>(query.page(), query.size());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordInfraAssembler.toOperationRecords(page.getRecords()), page.getTotal(),
                query.page(), query.size());
    }

    @Override
    public List<OperationAuditRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from,
            LocalDateTime to) {
        LambdaQueryWrapper<OperationLogInfraDataObj> wrapper = new LambdaQueryWrapper<OperationLogInfraDataObj>()
                .eq(OperationLogInfraDataObj::getTraceId, traceId)
                .ge(from != null, OperationLogInfraDataObj::getOccurredAt, from)
                .le(to != null, OperationLogInfraDataObj::getOccurredAt, to)
                .orderByAsc(OperationLogInfraDataObj::getOccurredAt);
        return AuditRecordInfraAssembler.toOperationRecords(mapper.selectList(wrapper));
    }

    @Override
    public Map<String, Long> countByResultSince(LocalDateTime since) {
        return mapper
                .selectMaps(new QueryWrapper<OperationLogInfraDataObj>().select("result", "count(*) as cnt")
                        .ge("occurred_at", since).groupBy("result"))
                .stream().collect(Collectors.toMap(row -> String.valueOf(row.get("result")),
                        row -> ((Number) row.get("cnt")).longValue()));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(new LambdaQueryWrapper<OperationLogInfraDataObj>()
                .lt(OperationLogInfraDataObj::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<OperationLogInfraDataObj> toWrapper(OperationLogQueryDomainValueObj query) {
        LambdaQueryWrapper<OperationLogInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.timeFrom() != null, OperationLogInfraDataObj::getOccurredAt, query.timeFrom());
        wrapper.le(query.timeTo() != null, OperationLogInfraDataObj::getOccurredAt, query.timeTo());
        wrapper.eq(hasText(query.userId()), OperationLogInfraDataObj::getUserId, query.userId());
        wrapper.eq(hasText(query.module()), OperationLogInfraDataObj::getModule, query.module());
        wrapper.eq(hasText(query.action()), OperationLogInfraDataObj::getAction, query.action());
        wrapper.eq(hasText(query.result()), OperationLogInfraDataObj::getResult, query.result());
        wrapper.eq(hasText(query.traceId()), OperationLogInfraDataObj::getTraceId, query.traceId());
        if (hasText(query.keyword())) {
            String keyword = query.keyword();
            wrapper.and(likeAny(keyword));
        }
        wrapper.orderByDesc(OperationLogInfraDataObj::getOccurredAt);
        return wrapper;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private Consumer<LambdaQueryWrapper<OperationLogInfraDataObj>> likeAny(String keyword) {
        return wrapper -> wrapper.like(OperationLogInfraDataObj::getPath, keyword).or()
                .like(OperationLogInfraDataObj::getUsername, keyword).or()
                .like(OperationLogInfraDataObj::getModule, keyword).or()
                .like(OperationLogInfraDataObj::getAction, keyword);
    }
}
