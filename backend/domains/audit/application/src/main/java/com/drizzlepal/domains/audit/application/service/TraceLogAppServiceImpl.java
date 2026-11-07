package com.drizzlepal.domains.audit.application.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.audit.application.port.AuditAuthorizationAppPort;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditEventTypeDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计日志查询应用服务实现：入口统一走动作级功能权限校验，查询直连各领域仓储。
 */
public class TraceLogAppServiceImpl implements TraceLogAppService, ApplicationService {

    /** 操作日志分页资源编码。 */
    private static final String RESOURCE_OPERATIONS_PAGE = "api.admin.logs.operations.page";

    /** 操作日志详情资源编码。 */
    private static final String RESOURCE_OPERATIONS_DETAIL = "api.admin.logs.operations.detail";

    /** 登录日志分页资源编码。 */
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
    private final LoginAuditRecordRepositoryDomainRepository loginRepository;

    /** 运行日志仓储。 */
    private final RuntimeLogRecordRepositoryDomainRepository runtimeRepository;

    /** 授权端口。 */
    private final AuditAuthorizationAppPort authorizationPort;

    /**
     * 构造审计查询服务。
     *
     * @param operationRepository 操作审计仓储
     * @param loginRepository     认证审计仓储
     * @param runtimeRepository   运行日志仓储
     * @param authorizationPort   授权端口
     */
    public TraceLogAppServiceImpl(OperationAuditRecordRepositoryDomainRepository operationRepository,
            LoginAuditRecordRepositoryDomainRepository loginRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository, AuditAuthorizationAppPort authorizationPort) {
        this.operationRepository = operationRepository;
        this.loginRepository = loginRepository;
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
    public PageResult<LoginAuditRecordDomainValueObj> pageLogins(LoginLogQueryDomainValueObj query, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_LOGINS_PAGE);
        return loginRepository.page(query);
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
        for (LoginAuditRecordDomainValueObj record : loginRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("LOGIN", record.getOccurredAt(), record.getEventType(),
                    describeEvent(record.getEventType()), describeLogin(record)));
        }
        for (RuntimeLogRecordDomainValueObj record : runtimeRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("RUNTIME", record.getOccurredAt(), record.getLevel(), record.getLogger(),
                    record.getMessage()));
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
        Map<String, Long> loginCounts = loginRepository.countByEventSince(todayStart);
        long loginSuccess = loginCounts.getOrDefault(LoginAuditEventTypeDomainValueObj.LOGIN_SUCCESS, 0L);
        long loginFail = loginCounts.entrySet().stream()
                .filter(entry -> !LoginAuditEventTypeDomainValueObj.LOGIN_SUCCESS.equals(entry.getKey()))
                .mapToLong(Map.Entry::getValue).sum();
        return new AuditStatsAppDto(operationTotal, loginSuccess, loginFail,
                runtimeRepository.countErrorSince(todayStart));
    }

    @Override
    public List<RegionStatAppDto> regionStats(int days, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_STATS);
        LocalDateTime since = LocalDate.now().minusDays(days - 1L).atStartOfDay();
        Map<String, RegionStatAppDto> merged = new LinkedHashMap<>();
        mergeOperationRegionStats(since, merged);
        mergeLoginRegionStats(since, merged);
        return merged.values().stream()
                .sorted(Comparator.comparingLong(RegionStatAppDto::getOperationCount).reversed()
                        .thenComparing(RegionStatAppDto::getProvince)
                        .thenComparing(RegionStatAppDto::getCity, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private void mergeOperationRegionStats(LocalDateTime since, Map<String, RegionStatAppDto> merged) {
        for (RegionStatDomainValueObj row : operationRepository.regionStatsSince(since)) {
            merged.put(regionKey(row), new RegionStatAppDto(row.getProvince(), row.getCity(), row.getOperationCount(), 0L,
                    row.getUniqueIpCount(), row.getErrorCount()));
        }
    }

    private void mergeLoginRegionStats(LocalDateTime since, Map<String, RegionStatAppDto> merged) {
        for (RegionStatDomainValueObj row : loginRepository.regionStatsSince(since)) {
            merged.computeIfAbsent(regionKey(row),
                    key -> new RegionStatAppDto(row.getProvince(), row.getCity(), 0L, 0L, 0L, 0L))
                    .addLoginCount(row.getLoginCount());
        }
    }

    private String regionKey(RegionStatDomainValueObj row) {
        return row.getProvince() + "|" + (row.getCity() == null ? "" : row.getCity());
    }

    private String moduleAction(String module, String action) {
        return (module == null ? "-" : module) + "." + (action == null ? "-" : action);
    }

    private String describeOperation(OperationAuditRecordDomainValueObj record) {
        return record.getMethod() + " " + record.getPath() + (record.getUserId() != null ? " user=" + record.getUserId() : "");
    }

    private String describeEvent(String eventType) {
        return switch (eventType) {
            case LoginAuditEventTypeDomainValueObj.LOGIN_SUCCESS -> "登录成功";
            case LoginAuditEventTypeDomainValueObj.LOGIN_FAIL -> "登录失败";
            case LoginAuditEventTypeDomainValueObj.LOGIN_LOCKED -> "登录失败（账号锁定）";
            case LoginAuditEventTypeDomainValueObj.LOGOUT -> "退出登录";
            case LoginAuditEventTypeDomainValueObj.LOGOUT_ALL -> "退出全部登录";
            case LoginAuditEventTypeDomainValueObj.REFRESH_REJECT -> "刷新令牌被拒";
            default -> eventType;
        };
    }

    private String describeLogin(LoginAuditRecordDomainValueObj record) {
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
