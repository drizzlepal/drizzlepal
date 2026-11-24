package com.drizzlepal.domains.audit.application.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionIpStatAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.audit.application.port.AuditAuthorizationAppPort;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditEventTypeDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 审计日志查询应用服务实现：入口统一走动作级功能权限校验，查询直连各领域仓储。
 */
public class TraceLogAppServiceImpl implements TraceLogAppService {

    /** 操作日志分页资源编码。 */
    private static final String RESOURCE_OPERATIONS_PAGE = "api.admin.logs.operations.page";

    /** 操作日志详情资源编码。 */
    private static final String RESOURCE_OPERATIONS_DETAIL = "api.admin.logs.operations.detail";

    /** 审计日志分页资源编码。 */
    private static final String RESOURCE_LOGINS_PAGE = "api.admin.logs.logins.page";

    /** 运行日志分页资源编码。 */
    private static final String RESOURCE_RUNTIME_PAGE = "api.admin.logs.runtime.page";

    /** 轨迹查询资源编码。 */
    private static final String RESOURCE_TRACE = "api.admin.logs.trace";

    /** 统计概览资源编码。 */
    private static final String RESOURCE_STATS = "api.admin.logs.stats";

    /** 单来源轨迹条数上限。 */
    private static final int TRACE_LIMIT_PER_SOURCE = 200;

    /** 操作审计仓储。 */
    private final OperationAuditRecordRepositoryDomainRepository operationRepository;

    /** 认证审计仓储。 */
    private final AuthAuditRecordRepositoryDomainRepository authAuditRepository;

    /** 运行日志仓储。 */
    private final RuntimeLogRecordRepositoryDomainRepository runtimeRepository;

    /** 授权端口。 */
    private final AuditAuthorizationAppPort authorizationPort;

    /**
     * 构造审计查询服务。
     *
     * @param operationRepository 操作审计仓储
     * @param auditRepository     认证审计仓储
     * @param runtimeRepository   运行日志仓储
     * @param authorizationPort   授权端口
     */
    public TraceLogAppServiceImpl(OperationAuditRecordRepositoryDomainRepository operationRepository,
            AuthAuditRecordRepositoryDomainRepository authAuditRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository, AuditAuthorizationAppPort authorizationPort) {
        this.operationRepository = operationRepository;
        this.authAuditRepository = authAuditRepository;
        this.runtimeRepository = runtimeRepository;
        this.authorizationPort = authorizationPort;
    }

    @Override
    public PageResult<OperationAuditRecordDomainValueObj> pageOperations(OperationLogQueryDomainValueObj query,
            String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_OPERATIONS_PAGE);
        return operationRepository.page(query);
    }

    @Override
    public OperationAuditRecordDomainValueObj operationDetail(String id, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_OPERATIONS_DETAIL);
        return operationRepository.findById(new OperationAuditIdDomainValueObj(id))
                .orElseThrow(() -> new EntityNotFoundAppException("操作日志不存在: " + id));
    }

    @Override
    public PageResult<AuthAuditRecordDomainValueObj> pageAuthAudits(AuditQueryDomainValueObj query,
            String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_LOGINS_PAGE);
        return authAuditRepository.page(query);
    }

    @Override
    public PageResult<RuntimeLogRecordDomainValueObj> pageRuntime(RuntimeLogQueryDomainValueObj query, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_RUNTIME_PAGE);
        return runtimeRepository.page(query);
    }

    @Override
    public AuditTraceViewAppDto trace(String traceId, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_TRACE);
        LocalDateTime to = LocalDateTime.now();
        LocalDateTime from = to.minusHours(24);
        List<AuditTraceEntryAppDto> entries = new ArrayList<>();
        for (OperationAuditRecordDomainValueObj record : operationRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("OPERATION", record.getOccurredAt(), record.getResult(),
                    moduleAction(record.getModule(), record.getAction()), describeOperation(record)));
        }
        for (AuthAuditRecordDomainValueObj record : authAuditRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("AUTH", record.getOccurredAt(), record.getEventType(),
                    describeEvent(record.getEventType()), describeAuthAudit(record)));
        }
        for (RuntimeLogRecordDomainValueObj record : runtimeRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("RUNTIME", record.getOccurredAt(), record.getLevel(),
                    record.getLogger(), record.getMessage()));
        }
        entries.sort(Comparator.comparing(AuditTraceEntryAppDto::getOccurredAt));
        return new AuditTraceViewAppDto(traceId, List.copyOf(entries));
    }

    @Override
    public AuditStatsAppDto stats(String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_STATS);
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Map<String, Long> operationCounts = operationRepository.countByResultSince(todayStart);
        long operationTotal = operationCounts.values().stream().mapToLong(Long::longValue).sum();
        Map<String, Long> authCounts = authAuditRepository.countByEventSince(todayStart);
        long auditSuccess = authCounts.getOrDefault(AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, 0L);
        // 审计失败只统计登录失败/锁定两类认证事件，权限授权类事件不计入失败口径
        long auditFail = authCounts.entrySet().stream()
                .filter(entry -> AuthAuditEventTypeDomainValueObj.LOGIN_FAIL.equals(entry.getKey())
                        || AuthAuditEventTypeDomainValueObj.LOGIN_LOCKED.equals(entry.getKey()))
                .mapToLong(Map.Entry::getValue).sum();
        return new AuditStatsAppDto(operationTotal, auditSuccess, auditFail,
                runtimeRepository.countErrorSince(todayStart));
    }

    @Override
    public List<RegionStatAppDto> regionStats(int days, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_STATS);
        LocalDateTime since = LocalDate.now().minusDays(days - 1L).atStartOfDay();
        Map<String, RegionStatAppDto> merged = new LinkedHashMap<>();
        mergeOperationRegionStats(since, merged);
        mergeAuditRegionStats(since, merged);
        return merged.values().stream()
                .sorted(Comparator.comparingLong(RegionStatAppDto::getOperationCount).reversed()
                        .thenComparing(RegionStatAppDto::getProvince)
                        .thenComparing(RegionStatAppDto::getCity, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public PageResult<RegionIpStatAppDto> regionIpStats(String province, String city, int days, String keyword,
            int page, int size, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_STATS);
        LocalDateTime since = LocalDate.now().minusDays(days - 1L).atStartOfDay();

        // 查询操作日志中的 IP 统计
        OperationLogQueryDomainValueObj opQuery = new OperationLogQueryDomainValueObj(page, size, since, null, null,
                null, null, null, null, keyword, province, city);
        PageResult<OperationAuditRecordDomainValueObj> opPage = operationRepository.page(opQuery);

        // 查询审计日志中的 IP 统计
        AuditQueryDomainValueObj auditQuery = new AuditQueryDomainValueObj(page, size, since, null, null,
                null, null, null, keyword, province, city);
        PageResult<AuthAuditRecordDomainValueObj> auditPage = authAuditRepository.page(auditQuery);

        // 合并去重并按出现频次排序
        Map<String, RegionIpStatAppDto> merged = new LinkedHashMap<>();

        // 处理操作日志
        for (OperationAuditRecordDomainValueObj record : opPage.getRecords()) {
            String ip = record.getClientIp();
            if (ip == null) {
                continue;
            }
            RegionIpStatAppDto existing = merged.get(ip);
            if (existing == null) {
                merged.put(ip, new RegionIpStatAppDto(ip, province, city, 1, 0, 0,
                        record.getOccurredAt() != null ? record.getOccurredAt().toString() : null));
            } else {
                long newOpCount = existing.getOperationCount() + 1;
                merged.put(ip, new RegionIpStatAppDto(ip, province, city, newOpCount,
                        existing.getAuditCount(), existing.getErrorCount(),
                        record.getOccurredAt() != null ? record.getOccurredAt().toString() : existing.getLastOccurredAt()));
            }
        }

        // 处理审计日志
        for (AuthAuditRecordDomainValueObj record : auditPage.getRecords()) {
            String ip = record.getClientIp();
            if (ip == null) {
                continue;
            }
            RegionIpStatAppDto existing = merged.get(ip);
            if (existing == null) {
                merged.put(ip, new RegionIpStatAppDto(ip, province, city, 0, 1, 0,
                        record.getOccurredAt() != null ? record.getOccurredAt().toString() : null));
            } else {
                long newAuditCount = existing.getAuditCount() + 1;
                merged.put(ip, new RegionIpStatAppDto(ip, province, city, existing.getOperationCount(),
                        newAuditCount, existing.getErrorCount(),
                        record.getOccurredAt() != null ? record.getOccurredAt().toString() : existing.getLastOccurredAt()));
            }
        }

        // 统计错误次数（操作日志中 result=FAIL）
        OperationLogQueryDomainValueObj errorQuery = new OperationLogQueryDomainValueObj(page, size, since, null, null,
                null, null, "FAIL", null, keyword, province, city);
        PageResult<OperationAuditRecordDomainValueObj> errorPage = operationRepository.page(errorQuery);
        for (OperationAuditRecordDomainValueObj record : errorPage.getRecords()) {
            String ip = record.getClientIp();
            if (ip == null) {
                continue;
            }
            RegionIpStatAppDto existing = merged.get(ip);
            if (existing == null) {
                merged.put(ip, new RegionIpStatAppDto(ip, province, city, 0, 0, 1,
                        record.getOccurredAt() != null ? record.getOccurredAt().toString() : null));
            } else {
                long newErrorCount = existing.getErrorCount() + 1;
                merged.put(ip, new RegionIpStatAppDto(ip, province, city, existing.getOperationCount(),
                        existing.getAuditCount(), newErrorCount,
                        record.getOccurredAt() != null ? record.getOccurredAt().toString() : existing.getLastOccurredAt()));
            }
        }

        // 按总次数（操作+审计）倒序排序
        List<RegionIpStatAppDto> sorted = merged.values().stream()
                .sorted(Comparator.comparingLong((RegionIpStatAppDto dto) -> dto.getOperationCount() + dto.getAuditCount()).reversed()
                        .thenComparing(Comparator.comparing(RegionIpStatAppDto::getLastOccurredAt, Comparator.nullsLast(Comparator.naturalOrder()))))
                .limit(size)
                .collect(Collectors.toList());

        // 返回总数（合并去重后的总数）
        long total = merged.size();
        return new PageResult<>(sorted, total, page, size);
    }

    private void mergeOperationRegionStats(LocalDateTime since, Map<String, RegionStatAppDto> merged) {
        for (RegionStatDomainValueObj row : operationRepository.regionStatsSince(since)) {
            merged.put(regionKey(row), new RegionStatAppDto(row.getProvince(), row.getCity(), row.getOperationCount(),
                    0L, row.getUniqueIpCount(), row.getErrorCount()));
        }
    }

    private void mergeAuditRegionStats(LocalDateTime since, Map<String, RegionStatAppDto> merged) {
        for (RegionStatDomainValueObj row : authAuditRepository.regionStatsSince(since)) {
            merged.computeIfAbsent(regionKey(row),
                    key -> new RegionStatAppDto(row.getProvince(), row.getCity(), 0L, 0L, 0L, 0L))
                    .addAuditCount(row.getAuditCount());
        }
    }

    private String regionKey(RegionStatDomainValueObj row) {
        return row.getProvince() + "|" + (row.getCity() == null ? "" : row.getCity());
    }

    private String moduleAction(String module, String action) {
        return (module == null ? "-" : module) + "." + (action == null ? "-" : action);
    }

    private String describeOperation(OperationAuditRecordDomainValueObj record) {
        return record.getMethod() + " " + record.getPath()
                + (record.getUserId() != null ? " user=" + record.getUserId() : "");
    }

    private String describeEvent(String eventType) {
        return switch (eventType) {
            case AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS -> "登录成功";
            case AuthAuditEventTypeDomainValueObj.LOGIN_FAIL -> "登录失败";
            case AuthAuditEventTypeDomainValueObj.LOGIN_LOCKED -> "登录失败（账号锁定）";
            case AuthAuditEventTypeDomainValueObj.LOGOUT -> "退出登录";
            case AuthAuditEventTypeDomainValueObj.LOGOUT_ALL -> "退出全部登录";
            case AuthAuditEventTypeDomainValueObj.REFRESH_REJECT -> "刷新令牌被拒";
            case AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED -> "资源权限检查通过";
            case AuthAuditEventTypeDomainValueObj.RESOURCE_ACCESS_GRANTED -> "资源访问授权";
            case AuthAuditEventTypeDomainValueObj.DATA_SCOPE_RESOLVED -> "数据权限范围解析";
            case AuthAuditEventTypeDomainValueObj.USER_SCOPE_CHECKED -> "用户作用域检查通过";
            default -> eventType;
        };
    }

    private String describeAuthAudit(AuthAuditRecordDomainValueObj record) {
        StringBuilder summary = new StringBuilder();
        if (record.getIdentifier() != null) {
            summary.append("identifier=").append(record.getIdentifier()).append(' ');
        }
        if (record.getUserId() != null) {
            summary.append("user=").append(record.getUserId()).append(' ');
        }
        if (record.getClientIp() != null) {
            summary.append("ip=").append(record.getClientIp());
        }
        return summary.toString();
    }
}