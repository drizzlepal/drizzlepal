package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordInfraAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.OperationLogInfraMapper;
import com.drizzlepal.domains.audit.infrastructure.port.IpLocationInfraPort;
import com.drizzlepal.domains.audit.infrastructure.port.IpLocationResultInfraPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 操作审计记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class OperationAuditRecordInfraRepository
        implements
            OperationAuditRecordRepositoryDomainRepository,
            InfrastructureRepository {

    /**
     * 批量插入大小
     */
    private static final int BATCH_INSERT_SIZE = 200;

    /**
     * 操作日志 Mapper
     */
    private final OperationLogInfraMapper mapper;

    /**
     * 日志记录器
     */
    private static final Logger log = LoggerFactory.getLogger(OperationAuditRecordInfraRepository.class);

    /**
     * IP 归属地解析端口（落库前按 clientIp 补齐地域字段）
     */
    private final IpLocationInfraPort ipLocationPort;

    /**
     * 构造仓储实现。
     *
     * @param mapper
     *        操作日志 Mapper
     * @param ipLocationPort
     *        IP 归属地解析端口（落库前按 clientIp 补齐地域字段）
     */
    public OperationAuditRecordInfraRepository(OperationLogInfraMapper mapper, IpLocationInfraPort ipLocationPort) {
        this.mapper = mapper;
        this.ipLocationPort = ipLocationPort;
    }

    @Override
    public void saveAll(List<OperationAuditRecordDomainValueObj> records) {
        Map<String, IpLocationResultInfraPort> locationMemo = new HashMap<>();
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            for (OperationAuditRecordDomainValueObj record : records.subList(from,
                    Math.min(from + BATCH_INSERT_SIZE, records.size()))) {
                mapper.insert(toEnrichedDo(record, locationMemo));
            }
        }
    }

    /** 领域记录转 DO，并按 clientIp 补齐归属地三列（同批同 IP 只解析一次）。 */
    private OperationLogInfraDataObj toEnrichedDo(OperationAuditRecordDomainValueObj record,
            Map<String, IpLocationResultInfraPort> locationMemo) {
        OperationLogInfraDataObj dataObject = AuditRecordInfraAssembler.toDo(record);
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
    public Optional<OperationAuditRecordDomainValueObj> findById(OperationAuditIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordInfraAssembler::toRecord);
    }

    @Override
    public PageResult<OperationAuditRecordDomainValueObj> page(OperationLogQueryDomainValueObj query) {
        Page<OperationLogInfraDataObj> page = new Page<>(query.getPage(), query.getSize());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordInfraAssembler.toOperationRecords(page.getRecords()), page.getTotal(),
                query.getPage(), query.getSize());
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
    public List<RegionStatDomainValueObj> regionStatsSince(LocalDateTime since) {
        return mapper
                .selectMaps(new QueryWrapper<OperationLogInfraDataObj>().select("province", "city",
                        "count(*) as operation_count", "count(*) filter (where result = 'FAIL') as error_count",
                        "count(distinct client_ip) as unique_ip_count")
                        .ge("occurred_at", since).isNotNull("province").groupBy("province", "city"))
                .stream().map(OperationAuditRecordInfraRepository::toOperationRegionStat).toList();
    }

    private static RegionStatDomainValueObj toOperationRegionStat(Map<String, Object> row) {
        return new RegionStatDomainValueObj(textOrNull(row.get("province")), textOrNull(row.get("city")),
                countOf(row, "operation_count"), 0L, countOf(row, "unique_ip_count"), countOf(row, "error_count"));
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(new LambdaQueryWrapper<OperationLogInfraDataObj>()
                .lt(OperationLogInfraDataObj::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<OperationLogInfraDataObj> toWrapper(OperationLogQueryDomainValueObj query) {
        LambdaQueryWrapper<OperationLogInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.getTimeFrom() != null, OperationLogInfraDataObj::getOccurredAt, query.getTimeFrom());
        wrapper.le(query.getTimeTo() != null, OperationLogInfraDataObj::getOccurredAt, query.getTimeTo());
        wrapper.eq(hasText(query.getUserId()), OperationLogInfraDataObj::getUserId, query.getUserId());
        wrapper.eq(hasText(query.getModule()), OperationLogInfraDataObj::getModule, query.getModule());
        wrapper.eq(hasText(query.getAction()), OperationLogInfraDataObj::getAction, query.getAction());
        wrapper.eq(hasText(query.getResult()), OperationLogInfraDataObj::getResult, query.getResult());
        wrapper.eq(hasText(query.getTraceId()), OperationLogInfraDataObj::getTraceId, query.getTraceId());
        wrapper.eq(hasText(query.getProvince()), OperationLogInfraDataObj::getProvince, query.getProvince());
        wrapper.eq(hasText(query.getCity()), OperationLogInfraDataObj::getCity, query.getCity());
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword();
            wrapper.and(likeAny(keyword));
        }
        wrapper.orderByDesc(OperationLogInfraDataObj::getOccurredAt);
        return wrapper;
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

    private Consumer<LambdaQueryWrapper<OperationLogInfraDataObj>> likeAny(String keyword) {
        return wrapper -> wrapper.like(OperationLogInfraDataObj::getPath, keyword).or()
                .like(OperationLogInfraDataObj::getUsername, keyword).or()
                .like(OperationLogInfraDataObj::getModule, keyword).or()
                .like(OperationLogInfraDataObj::getAction, keyword);
    }

    @Override
    public long createFuturePartitions(int monthsAhead) {
        try {
            // 调用数据库函数创建未来分区
            mapper.createFuturePartitions(monthsAhead);
            return monthsAhead;
        } catch (Exception e) {
            log.warn("创建操作日志分区失败: {}", e.getMessage());
            return 0L;
        }
    }

    @Override
    public long detachOldPartitions(int retentionMonths) {
        try {
            // 调用数据库函数分离旧分区
            mapper.detachOldPartitions(retentionMonths);
            return retentionMonths;
        } catch (Exception e) {
            log.warn("分离旧操作日志分区失败: {}", e.getMessage());
            return 0L;
        }
    }
}
