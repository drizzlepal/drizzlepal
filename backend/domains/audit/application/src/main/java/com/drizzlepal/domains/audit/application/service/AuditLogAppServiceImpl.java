package com.drizzlepal.domains.audit.application.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.audit.application.port.AuditAuthorizationAppPort;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditEventType;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecord;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQuery;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditId;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecord;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQuery;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQuery;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecord;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计日志查询应用服务实现：入口统一走动作级功能权限校验，查询直连各领域仓储。
 */
public class AuditLogAppServiceImpl implements AuditLogAppService, ApplicationService {

    private static final String RESOURCE_OPERATIONS_PAGE = "api.admin.logs.operations.page";

    private static final String RESOURCE_OPERATIONS_DETAIL = "api.admin.logs.operations.detail";

    private static final String RESOURCE_LOGINS_PAGE = "api.admin.logs.logins.page";

    private static final String RESOURCE_RUNTIME_PAGE = "api.admin.logs.runtime.page";

    private static final String RESOURCE_TRACE = "api.admin.logs.trace";

    private static final String RESOURCE_STATS = "api.admin.logs.stats";

    private static final int TRACE_LIMIT_PER_SOURCE = 200;

    private final OperationAuditRecordRepository operationRepository;

    private final LoginAuditRecordRepository loginRepository;

    private final RuntimeLogRecordRepository runtimeRepository;

    private final AuditAuthorizationAppPort authorizationPort;

    /**
     * 构造审计查询服务。
     *
     * @param operationRepository 操作审计仓储
     * @param loginRepository     认证审计仓储
     * @param runtimeRepository   运行日志仓储
     * @param authorizationPort   授权端口
     */
    public AuditLogAppServiceImpl(OperationAuditRecordRepository operationRepository,
            LoginAuditRecordRepository loginRepository, RuntimeLogRecordRepository runtimeRepository,
            AuditAuthorizationAppPort authorizationPort) {
        this.operationRepository = operationRepository;
        this.loginRepository = loginRepository;
        this.runtimeRepository = runtimeRepository;
        this.authorizationPort = authorizationPort;
    }

    @Override
    public PageResult<OperationAuditRecord> pageOperations(OperationLogQuery query, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_OPERATIONS_PAGE);
        return operationRepository.page(query);
    }

    @Override
    public OperationAuditRecord operationDetail(String id, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_OPERATIONS_DETAIL);
        return operationRepository.findById(new OperationAuditId(id))
                .orElseThrow(() -> new EntityNotFoundAppException("操作日志不存在: " + id));
    }

    @Override
    public PageResult<LoginAuditRecord> pageLogins(LoginLogQuery query, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_LOGINS_PAGE);
        return loginRepository.page(query);
    }

    @Override
    public PageResult<RuntimeLogRecord> pageRuntime(RuntimeLogQuery query, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_RUNTIME_PAGE);
        return runtimeRepository.page(query);
    }

    @Override
    public AuditTraceViewAppDto trace(String traceId, String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_TRACE);
        LocalDateTime to = LocalDateTime.now();
        LocalDateTime from = to.minusHours(24);
        List<AuditTraceEntryAppDto> entries = new ArrayList<>();
        for (OperationAuditRecord record : operationRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("OPERATION", record.occurredAt(), record.result(),
                    moduleAction(record.module(), record.action()), describeOperation(record)));
        }
        for (LoginAuditRecord record : loginRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("LOGIN", record.occurredAt(), record.eventType(),
                    describeEvent(record.eventType()), describeLogin(record)));
        }
        for (RuntimeLogRecord record : runtimeRepository.findByTraceId(traceId, from, to)) {
            entries.add(new AuditTraceEntryAppDto("RUNTIME", record.occurredAt(), record.level(), record.logger(),
                    record.message()));
        }
        entries.sort(Comparator.comparing(AuditTraceEntryAppDto::occurredAt));
        return new AuditTraceViewAppDto(traceId, List.copyOf(entries));
    }

    @Override
    public AuditStatsAppDto stats(String userId) {
        authorizationPort.ensureResourceGranted(userId, RESOURCE_STATS);
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Map<String, Long> operationCounts = operationRepository.countByResultSince(todayStart);
        long operationTotal = operationCounts.values().stream().mapToLong(Long::longValue).sum();
        Map<String, Long> loginCounts = loginRepository.countByEventSince(todayStart);
        long loginSuccess = loginCounts.getOrDefault(LoginAuditEventType.LOGIN_SUCCESS, 0L);
        long loginFail = loginCounts.entrySet().stream()
                .filter(entry -> !LoginAuditEventType.LOGIN_SUCCESS.equals(entry.getKey()))
                .mapToLong(Map.Entry::getValue).sum();
        return new AuditStatsAppDto(operationTotal, loginSuccess, loginFail,
                runtimeRepository.countErrorSince(todayStart));
    }

    private String moduleAction(String module, String action) {
        return (module == null ? "-" : module) + "." + (action == null ? "-" : action);
    }

    private String describeOperation(OperationAuditRecord record) {
        return record.method() + " " + record.path() + (record.userId() != null ? " user=" + record.userId() : "");
    }

    private String describeEvent(String eventType) {
        return switch (eventType) {
            case LoginAuditEventType.LOGIN_SUCCESS -> "登录成功";
            case LoginAuditEventType.LOGIN_FAIL -> "登录失败";
            case LoginAuditEventType.LOGIN_LOCKED -> "登录失败（账号锁定）";
            case LoginAuditEventType.LOGOUT -> "退出登录";
            case LoginAuditEventType.LOGOUT_ALL -> "退出全部登录";
            case LoginAuditEventType.REFRESH_REJECT -> "刷新令牌被拒";
            default -> eventType;
        };
    }

    private String describeLogin(LoginAuditRecord record) {
        StringBuilder summary = new StringBuilder();
        if (record.identifier() != null) {
            summary.append("identifier=").append(record.identifier()).append(' ');
        }
        if (record.userId() != null) {
            summary.append("user=").append(record.userId()).append(' ');
        }
        if (record.clientIp() != null) {
            summary.append("ip=").append(record.clientIp());
        }
        return summary.toString();
    }
}
