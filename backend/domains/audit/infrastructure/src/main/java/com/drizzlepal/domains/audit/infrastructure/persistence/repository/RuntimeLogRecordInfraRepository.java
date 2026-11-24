package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordInfraAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.RuntimeLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.RuntimeLogInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import org.springframework.stereotype.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 运行日志记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class RuntimeLogRecordInfraRepository
        implements
            RuntimeLogRecordRepositoryDomainRepository,
            InfrastructureRepository {

    /**
     * 批量插入大小
     */
    private static final int BATCH_INSERT_SIZE = 200;

    /**
     * 运行日志 Mapper
     */
    private final RuntimeLogInfraMapper mapper;

    /**
     * 日志记录器
     */
    private static final Logger log = LoggerFactory.getLogger(RuntimeLogRecordInfraRepository.class);

    /**
     * 构造仓储实现。
     *
     * @param mapper
     *        运行日志 Mapper
     */
    public RuntimeLogRecordInfraRepository(RuntimeLogInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void saveAll(List<RuntimeLogRecordDomainValueObj> records) {
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            records.subList(from, Math.min(from + BATCH_INSERT_SIZE, records.size()))
                    .forEach(record -> mapper.insert(AuditRecordInfraAssembler.toDo(record)));
        }
    }

    @Override
    public Optional<RuntimeLogRecordDomainValueObj> findById(RuntimeLogIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordInfraAssembler::toRecord);
    }

    @Override
    public PageResult<RuntimeLogRecordDomainValueObj> page(RuntimeLogQueryDomainValueObj query) {
        Page<RuntimeLogInfraDataObj> page = new Page<>(query.getPage(), query.getSize());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordInfraAssembler.toRuntimeRecords(page.getRecords()), page.getTotal(),
                query.getPage(), query.getSize());
    }

    @Override
    public List<RuntimeLogRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<RuntimeLogInfraDataObj> wrapper = new LambdaQueryWrapper<RuntimeLogInfraDataObj>()
                .eq(RuntimeLogInfraDataObj::getTraceId, traceId)
                .ge(from != null, RuntimeLogInfraDataObj::getOccurredAt, from)
                .le(to != null, RuntimeLogInfraDataObj::getOccurredAt, to)
                .orderByAsc(RuntimeLogInfraDataObj::getOccurredAt);
        return AuditRecordInfraAssembler.toRuntimeRecords(mapper.selectList(wrapper));
    }

    @Override
    public long countErrorSince(LocalDateTime since) {
        return mapper.selectCount(new LambdaQueryWrapper<RuntimeLogInfraDataObj>()
                .eq(RuntimeLogInfraDataObj::getLevel, "ERROR").ge(RuntimeLogInfraDataObj::getOccurredAt, since));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(
                new LambdaQueryWrapper<RuntimeLogInfraDataObj>().lt(RuntimeLogInfraDataObj::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<RuntimeLogInfraDataObj> toWrapper(RuntimeLogQueryDomainValueObj query) {
        LambdaQueryWrapper<RuntimeLogInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.getTimeFrom() != null, RuntimeLogInfraDataObj::getOccurredAt, query.getTimeFrom());
        wrapper.le(query.getTimeTo() != null, RuntimeLogInfraDataObj::getOccurredAt, query.getTimeTo());
        wrapper.eq(hasText(query.getLevel()), RuntimeLogInfraDataObj::getLevel, query.getLevel());
        wrapper.eq(hasText(query.getService()), RuntimeLogInfraDataObj::getService, query.getService());
        wrapper.eq(hasText(query.getTraceId()), RuntimeLogInfraDataObj::getTraceId, query.getTraceId());
        if (hasText(query.getLoggerKeyword())) {
            wrapper.like(RuntimeLogInfraDataObj::getLogger, query.getLoggerKeyword());
        }
        if (hasText(query.getMessageKeyword())) {
            String keyword = query.getMessageKeyword();
            Consumer<LambdaQueryWrapper<RuntimeLogInfraDataObj>> likeAny = likeAnyKeyword(keyword);
            wrapper.and(likeAny);
        }
        wrapper.orderByDesc(RuntimeLogInfraDataObj::getOccurredAt);
        return wrapper;
    }

    private Consumer<LambdaQueryWrapper<RuntimeLogInfraDataObj>> likeAnyKeyword(String keyword) {
        return wrapper -> wrapper.like(RuntimeLogInfraDataObj::getMessage, keyword).or()
                .like(RuntimeLogInfraDataObj::getException, keyword);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Override
    public long createFuturePartitions(int monthsAhead) {
        try {
            mapper.createFuturePartitions(monthsAhead);
            return monthsAhead;
        } catch (Exception e) {
            log.warn("创建运行日志分区失败: {}", e.getMessage());
            return 0L;
        }
    }

    @Override
    public long detachOldPartitions(int retentionMonths) {
        try {
            mapper.detachOldPartitions(retentionMonths);
            return retentionMonths;
        } catch (Exception e) {
            log.warn("分离旧运行日志分区失败: {}", e.getMessage());
            return 0L;
        }
    }
}
