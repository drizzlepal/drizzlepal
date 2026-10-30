package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.LoginLogDO;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.LoginLogMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import org.springframework.stereotype.Repository;

/**
 * 认证审计记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class LoginAuditRecordRepositoryImpl implements LoginAuditRecordRepositoryDomainRepository {

    private static final int BATCH_INSERT_SIZE = 200;

    private final LoginLogMapper mapper;

    /**
     * 构造仓储实现。
     *
     * @param mapper 登录日志 Mapper
     */
    public LoginAuditRecordRepositoryImpl(LoginLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void saveAll(List<LoginAuditRecordDomainValueObj> records) {
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            records.subList(from, Math.min(from + BATCH_INSERT_SIZE, records.size()))
                    .forEach(record -> mapper.insert(AuditRecordAssembler.toDo(record)));
        }
    }

    @Override
    public Optional<LoginAuditRecordDomainValueObj> findById(LoginAuditIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordAssembler::toRecord);
    }

    @Override
    public PageResult<LoginAuditRecordDomainValueObj> page(LoginLogQueryDomainValueObj query) {
        Page<LoginLogDO> page = new Page<>(query.page(), query.size());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordAssembler.toLoginRecords(page.getRecords()), page.getTotal(), query.page(),
                query.size());
    }

    @Override
    public List<LoginAuditRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<LoginLogDO> wrapper = new LambdaQueryWrapper<LoginLogDO>()
                .eq(LoginLogDO::getTraceId, traceId).ge(from != null, LoginLogDO::getOccurredAt, from)
                .le(to != null, LoginLogDO::getOccurredAt, to).orderByAsc(LoginLogDO::getOccurredAt);
        return AuditRecordAssembler.toLoginRecords(mapper.selectList(wrapper));
    }

    @Override
    public Map<String, Long> countByEventSince(LocalDateTime since) {
        return mapper
                .selectMaps(new QueryWrapper<LoginLogDO>().select("event", "count(*) as cnt").ge("occurred_at", since)
                        .groupBy("event"))
                .stream().collect(Collectors.toMap(row -> String.valueOf(row.get("event")),
                        row -> ((Number) row.get("cnt")).longValue()));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(new LambdaQueryWrapper<LoginLogDO>().lt(LoginLogDO::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<LoginLogDO> toWrapper(LoginLogQueryDomainValueObj query) {
        LambdaQueryWrapper<LoginLogDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.timeFrom() != null, LoginLogDO::getOccurredAt, query.timeFrom());
        wrapper.le(query.timeTo() != null, LoginLogDO::getOccurredAt, query.timeTo());
        wrapper.eq(hasText(query.eventType()), LoginLogDO::getEvent, query.eventType());
        wrapper.eq(hasText(query.terminal()), LoginLogDO::getTerminal, query.terminal());
        wrapper.eq(hasText(query.traceId()), LoginLogDO::getTraceId, query.traceId());
        if (hasText(query.identifier())) {
            wrapper.like(LoginLogDO::getIdentifier, query.identifier());
        }
        if (hasText(query.keyword())) {
            String keyword = query.keyword();
            Consumer<LambdaQueryWrapper<LoginLogDO>> likeAny = likeAnyKeyword(keyword);
            wrapper.and(likeAny);
        }
        wrapper.orderByDesc(LoginLogDO::getOccurredAt);
        return wrapper;
    }

    private Consumer<LambdaQueryWrapper<LoginLogDO>> likeAnyKeyword(String keyword) {
        return wrapper -> wrapper.like(LoginLogDO::getIdentifier, keyword).or().like(LoginLogDO::getUsername, keyword)
                .or().like(LoginLogDO::getFailReason, keyword);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
