package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.RuntimeLogDO;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.RuntimeLogMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import org.springframework.stereotype.Repository;

/**
 * 运行日志记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class RuntimeLogRecordRepositoryImpl implements RuntimeLogRecordRepositoryDomainRepository {

    private static final int BATCH_INSERT_SIZE = 200;

    private final RuntimeLogMapper mapper;

    /**
     * 构造仓储实现。
     *
     * @param mapper 运行日志 Mapper
     */
    public RuntimeLogRecordRepositoryImpl(RuntimeLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void saveAll(List<RuntimeLogRecordDomainValueObj> records) {
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            records.subList(from, Math.min(from + BATCH_INSERT_SIZE, records.size()))
                    .forEach(record -> mapper.insert(AuditRecordAssembler.toDo(record)));
        }
    }

    @Override
    public Optional<RuntimeLogRecordDomainValueObj> findById(RuntimeLogIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordAssembler::toRecord);
    }

    @Override
    public PageResult<RuntimeLogRecordDomainValueObj> page(RuntimeLogQueryDomainValueObj query) {
        Page<RuntimeLogDO> page = new Page<>(query.page(), query.size());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordAssembler.toRuntimeRecords(page.getRecords()), page.getTotal(), query.page(),
                query.size());
    }

    @Override
    public List<RuntimeLogRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<RuntimeLogDO> wrapper = new LambdaQueryWrapper<RuntimeLogDO>()
                .eq(RuntimeLogDO::getTraceId, traceId).ge(from != null, RuntimeLogDO::getOccurredAt, from)
                .le(to != null, RuntimeLogDO::getOccurredAt, to).orderByAsc(RuntimeLogDO::getOccurredAt);
        return AuditRecordAssembler.toRuntimeRecords(mapper.selectList(wrapper));
    }

    @Override
    public long countErrorSince(LocalDateTime since) {
        return mapper.selectCount(new LambdaQueryWrapper<RuntimeLogDO>().eq(RuntimeLogDO::getLevel, "ERROR")
                .ge(RuntimeLogDO::getOccurredAt, since));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(new LambdaQueryWrapper<RuntimeLogDO>().lt(RuntimeLogDO::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<RuntimeLogDO> toWrapper(RuntimeLogQueryDomainValueObj query) {
        LambdaQueryWrapper<RuntimeLogDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.timeFrom() != null, RuntimeLogDO::getOccurredAt, query.timeFrom());
        wrapper.le(query.timeTo() != null, RuntimeLogDO::getOccurredAt, query.timeTo());
        wrapper.eq(hasText(query.level()), RuntimeLogDO::getLevel, query.level());
        wrapper.eq(hasText(query.service()), RuntimeLogDO::getService, query.service());
        wrapper.eq(hasText(query.traceId()), RuntimeLogDO::getTraceId, query.traceId());
        if (hasText(query.loggerKeyword())) {
            wrapper.like(RuntimeLogDO::getLogger, query.loggerKeyword());
        }
        if (hasText(query.messageKeyword())) {
            String keyword = query.messageKeyword();
            Consumer<LambdaQueryWrapper<RuntimeLogDO>> likeAny = likeAnyKeyword(keyword);
            wrapper.and(likeAny);
        }
        wrapper.orderByDesc(RuntimeLogDO::getOccurredAt);
        return wrapper;
    }

    private Consumer<LambdaQueryWrapper<RuntimeLogDO>> likeAnyKeyword(String keyword) {
        return wrapper -> wrapper.like(RuntimeLogDO::getMessage, keyword).or().like(RuntimeLogDO::getException,
                keyword);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
