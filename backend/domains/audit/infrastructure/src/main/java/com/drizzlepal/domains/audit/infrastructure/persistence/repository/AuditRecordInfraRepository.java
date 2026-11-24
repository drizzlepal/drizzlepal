package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordInfraAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.AuditInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.AuditInfraMapper;
import com.drizzlepal.domains.audit.infrastructure.port.IpLocationInfraPort;
import com.drizzlepal.domains.audit.infrastructure.port.IpLocationResultInfraPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import org.springframework.stereotype.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 审计记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class AuditRecordInfraRepository
        implements AuthAuditRecordRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 批量插入大小
     */
    private static final int BATCH_INSERT_SIZE = 200;

    /**
     * 审计日志 Mapper
     */
    private final AuditInfraMapper mapper;

    /**
     * 日志记录器
     */
    private static final Logger log = LoggerFactory.getLogger(AuditRecordInfraRepository.class);

    /**
     * IP 归属地解析端口（落库前按 clientIp 补齐地域字段）
     */
    private final IpLocationInfraPort ipLocationPort;

    /**
     * 构造仓储实现。
     *
     * @param mapper         审计日志 Mapper
     * @param ipLocationPort IP 归属地解析端口（落库前按 clientIp 补齐地域字段）
     */
    public AuditRecordInfraRepository(AuditInfraMapper mapper, IpLocationInfraPort ipLocationPort) {
        this.mapper = mapper;
        this.ipLocationPort = ipLocationPort;
    }

    @Override
    public void saveAll(List<AuthAuditRecordDomainValueObj> records) {
        Map<String, IpLocationResultInfraPort> locationMemo = new HashMap<>();
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            for (AuthAuditRecordDomainValueObj record : records.subList(from,
                    Math.min(from + BATCH_INSERT_SIZE, records.size()))) {
                mapper.insert(toEnrichedDo(record, locationMemo));
            }
        }
    }

    /** 领域记录转 DO，并按 clientIp 补齐归属地三列（同批同 IP 只解析一次）。 */
    private AuditInfraDataObj toEnrichedDo(AuthAuditRecordDomainValueObj record,
            Map<String, IpLocationResultInfraPort> locationMemo) {
        AuditInfraDataObj dataObject = AuditRecordInfraAssembler.toDo(record);
        if (dataObject.getClientIp() == null) {
            return dataObject;
        }
        IpLocationResultInfraPort location = locationMemo.computeIfAbsent(dataObject.getClientIp(),
                this::resolveLocation);
        dataObject.setCountry(location.getCountry());
        dataObject.setProvince(location.getProvince());
        dataObject.setCity(location.getCity());
        return dataObject;
    }

    private IpLocationResultInfraPort resolveLocation(String clientIp) {
        return ipLocationPort.resolve(clientIp);
    }

    @Override
    public Optional<AuthAuditRecordDomainValueObj> findById(AuthAuditIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordInfraAssembler::toRecord);
    }

    @Override
    public PageResult<AuthAuditRecordDomainValueObj> page(AuditQueryDomainValueObj query) {
        Page<AuditInfraDataObj> page = new Page<>(query.getPage(), query.getSize());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordInfraAssembler.toAudits(page.getRecords()), page.getTotal(),
                query.getPage(), query.getSize());
    }

    @Override
    public List<AuthAuditRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<AuditInfraDataObj> wrapper = new LambdaQueryWrapper<AuditInfraDataObj>()
                .eq(AuditInfraDataObj::getTraceId, traceId)
                .ge(from != null, AuditInfraDataObj::getOccurredAt, from)
                .le(to != null, AuditInfraDataObj::getOccurredAt, to)
                .orderByAsc(AuditInfraDataObj::getOccurredAt);
        return AuditRecordInfraAssembler.toAudits(mapper.selectList(wrapper));
    }

    @Override
    public Map<String, Long> countByEventSince(LocalDateTime since) {
        return mapper
                .selectMaps(new QueryWrapper<AuditInfraDataObj>().select("event", "count(*) as cnt")
                        .ge("occurred_at", since).groupBy("event"))
                .stream().collect(Collectors.toMap(row -> String.valueOf(row.get("event")),
                        row -> ((Number) row.get("cnt")).longValue()));
    }

    @Override
    public List<RegionStatDomainValueObj> regionStatsSince(LocalDateTime since) {
        return mapper
                .selectMaps(
                        new QueryWrapper<AuditInfraDataObj>().select("province", "city", "count(*) as audit_count")
                                .ge("occurred_at", since).isNotNull("province").groupBy("province", "city"))
                .stream().map(AuditRecordInfraRepository::toAuditRegionStat).toList();
    }

    private static RegionStatDomainValueObj toAuditRegionStat(Map<String, Object> row) {
        return new RegionStatDomainValueObj(textOrNull(row.get("province")), textOrNull(row.get("city")), 0L,
                countOf(row, "audit_count"), 0L, 0L);
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(
                new LambdaQueryWrapper<AuditInfraDataObj>().lt(AuditInfraDataObj::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<AuditInfraDataObj> toWrapper(AuditQueryDomainValueObj query) {
        LambdaQueryWrapper<AuditInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.getTimeFrom() != null, AuditInfraDataObj::getOccurredAt, query.getTimeFrom());
        wrapper.le(query.getTimeTo() != null, AuditInfraDataObj::getOccurredAt, query.getTimeTo());
        wrapper.eq(hasText(query.getEventType()), AuditInfraDataObj::getEvent, query.getEventType());
        wrapper.eq(hasText(query.getTerminal()), AuditInfraDataObj::getTerminal, query.getTerminal());
        wrapper.eq(hasText(query.getTraceId()), AuditInfraDataObj::getTraceId, query.getTraceId());
        wrapper.eq(hasText(query.getProvince()), AuditInfraDataObj::getProvince, query.getProvince());
        wrapper.eq(hasText(query.getCity()), AuditInfraDataObj::getCity, query.getCity());
        if (hasText(query.getIdentifier())) {
            wrapper.like(AuditInfraDataObj::getIdentifier, query.getIdentifier());
        }
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword();
            Consumer<LambdaQueryWrapper<AuditInfraDataObj>> likeAny = likeAnyKeyword(keyword);
            wrapper.and(likeAny);
        }
        wrapper.orderByDesc(AuditInfraDataObj::getOccurredAt);
        return wrapper;
    }

    private Consumer<LambdaQueryWrapper<AuditInfraDataObj>> likeAnyKeyword(String keyword) {
        return wrapper -> wrapper.like(AuditInfraDataObj::getIdentifier, keyword).or()
                .like(AuditInfraDataObj::getUsername, keyword).or()
                .like(AuditInfraDataObj::getFailReason, keyword);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String textOrNull(Object value) {
        return value == null || String.valueOf(value).isEmpty() ? null : String.valueOf(value);
    }

    private static long countOf(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    @Override
    public long createFuturePartitions(int monthsAhead) {
        try {
            mapper.createFuturePartitions(monthsAhead);
            return monthsAhead;
        } catch (Exception e) {
            log.warn("创建审计日志分区失败: {}", e.getMessage());
            return 0L;
        }
    }

    @Override
    public long detachOldPartitions(int retentionMonths) {
        try {
            mapper.detachOldPartitions(retentionMonths);
            return retentionMonths;
        } catch (Exception e) {
            log.warn("分离旧审计日志分区失败: {}", e.getMessage());
            return 0L;
        }
    }
}
