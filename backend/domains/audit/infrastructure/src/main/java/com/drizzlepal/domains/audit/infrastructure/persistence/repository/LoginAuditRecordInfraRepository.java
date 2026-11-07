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
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordInfraAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.LoginLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.LoginLogInfraMapper;
import com.drizzlepal.domains.audit.infrastructure.port.IpLocationInfraPort;
import com.drizzlepal.domains.audit.infrastructure.port.IpLocationResultInfraPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import org.springframework.stereotype.Repository;

/**
 * 认证审计记录仓储实现：MyBatis-Plus 直查，查询结果按 occurred_at 倒序。
 */
@Repository
public class LoginAuditRecordInfraRepository
        implements
            LoginAuditRecordRepositoryDomainRepository,
            InfrastructureRepository {

    /**
     * 批量插入大小
     */
    private static final int BATCH_INSERT_SIZE = 200;

    /**
     * 登录日志 Mapper
     */
    private final LoginLogInfraMapper mapper;

    /**
     * IP 归属地解析端口（落库前按 clientIp 补齐地域字段）
     */
    private final IpLocationInfraPort ipLocationPort;

    /**
     * 构造仓储实现。
     *
     * @param mapper
     *        登录日志 Mapper
     * @param ipLocationPort
     *        IP 归属地解析端口（落库前按 clientIp 补齐地域字段）
     */
    public LoginAuditRecordInfraRepository(LoginLogInfraMapper mapper, IpLocationInfraPort ipLocationPort) {
        this.mapper = mapper;
        this.ipLocationPort = ipLocationPort;
    }

    @Override
    public void saveAll(List<LoginAuditRecordDomainValueObj> records) {
        Map<String, IpLocationResultInfraPort> locationMemo = new HashMap<>();
        for (int from = 0; from < records.size(); from += BATCH_INSERT_SIZE) {
            for (LoginAuditRecordDomainValueObj record : records.subList(from,
                    Math.min(from + BATCH_INSERT_SIZE, records.size()))) {
                mapper.insert(toEnrichedDo(record, locationMemo));
            }
        }
    }

    /** 领域记录转 DO，并按 clientIp 补齐归属地三列（同批同 IP 只解析一次）。 */
    private LoginLogInfraDataObj toEnrichedDo(LoginAuditRecordDomainValueObj record,
            Map<String, IpLocationResultInfraPort> locationMemo) {
        LoginLogInfraDataObj dataObject = AuditRecordInfraAssembler.toDo(record);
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
    public Optional<LoginAuditRecordDomainValueObj> findById(LoginAuditIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectById(id.getValue())).map(AuditRecordInfraAssembler::toRecord);
    }

    @Override
    public PageResult<LoginAuditRecordDomainValueObj> page(LoginLogQueryDomainValueObj query) {
        Page<LoginLogInfraDataObj> page = new Page<>(query.getPage(), query.getSize());
        mapper.selectPage(page, toWrapper(query));
        return new PageResult<>(AuditRecordInfraAssembler.toLoginRecords(page.getRecords()), page.getTotal(),
                query.getPage(), query.getSize());
    }

    @Override
    public List<LoginAuditRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to) {
        LambdaQueryWrapper<LoginLogInfraDataObj> wrapper = new LambdaQueryWrapper<LoginLogInfraDataObj>()
                .eq(LoginLogInfraDataObj::getTraceId, traceId)
                .ge(from != null, LoginLogInfraDataObj::getOccurredAt, from)
                .le(to != null, LoginLogInfraDataObj::getOccurredAt, to)
                .orderByAsc(LoginLogInfraDataObj::getOccurredAt);
        return AuditRecordInfraAssembler.toLoginRecords(mapper.selectList(wrapper));
    }

    @Override
    public Map<String, Long> countByEventSince(LocalDateTime since) {
        return mapper
                .selectMaps(new QueryWrapper<LoginLogInfraDataObj>().select("event", "count(*) as cnt")
                        .ge("occurred_at", since).groupBy("event"))
                .stream().collect(Collectors.toMap(row -> String.valueOf(row.get("event")),
                        row -> ((Number) row.get("cnt")).longValue()));
    }

    @Override
    public List<RegionStatDomainValueObj> regionStatsSince(LocalDateTime since) {
        return mapper
                .selectMaps(new QueryWrapper<LoginLogInfraDataObj>().select("province", "city", "count(*) as login_count")
                        .ge("occurred_at", since).isNotNull("province").groupBy("province", "city"))
                .stream().map(LoginAuditRecordInfraRepository::toLoginRegionStat).toList();
    }

    private static RegionStatDomainValueObj toLoginRegionStat(Map<String, Object> row) {
        return new RegionStatDomainValueObj(textOrNull(row.get("province")), textOrNull(row.get("city")), 0L,
                countOf(row, "login_count"), 0L, 0L);
    }

    @Override
    public long deleteOccurredBefore(LocalDateTime threshold) {
        return mapper.delete(
                new LambdaQueryWrapper<LoginLogInfraDataObj>().lt(LoginLogInfraDataObj::getOccurredAt, threshold));
    }

    private LambdaQueryWrapper<LoginLogInfraDataObj> toWrapper(LoginLogQueryDomainValueObj query) {
        LambdaQueryWrapper<LoginLogInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(query.getTimeFrom() != null, LoginLogInfraDataObj::getOccurredAt, query.getTimeFrom());
        wrapper.le(query.getTimeTo() != null, LoginLogInfraDataObj::getOccurredAt, query.getTimeTo());
        wrapper.eq(hasText(query.getEventType()), LoginLogInfraDataObj::getEvent, query.getEventType());
        wrapper.eq(hasText(query.getTerminal()), LoginLogInfraDataObj::getTerminal, query.getTerminal());
        wrapper.eq(hasText(query.getTraceId()), LoginLogInfraDataObj::getTraceId, query.getTraceId());
        if (hasText(query.getIdentifier())) {
            wrapper.like(LoginLogInfraDataObj::getIdentifier, query.getIdentifier());
        }
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword();
            Consumer<LambdaQueryWrapper<LoginLogInfraDataObj>> likeAny = likeAnyKeyword(keyword);
            wrapper.and(likeAny);
        }
        wrapper.orderByDesc(LoginLogInfraDataObj::getOccurredAt);
        return wrapper;
    }

    private Consumer<LambdaQueryWrapper<LoginLogInfraDataObj>> likeAnyKeyword(String keyword) {
        return wrapper -> wrapper.like(LoginLogInfraDataObj::getIdentifier, keyword).or()
                .like(LoginLogInfraDataObj::getUsername, keyword).or()
                .like(LoginLogInfraDataObj::getFailReason, keyword);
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
}
