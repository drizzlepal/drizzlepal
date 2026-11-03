package com.drizzlepal.domains.audit.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.AuditRecordPolicy;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.service.AuditLogAppService;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditRegionStatsInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditStatsInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditTraceInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.LoginLogPageInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.LoginLogInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.OperationLogPageInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.OperationLogInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RegionStatInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RuntimeLogPageInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RuntimeLogInfraResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 审计日志管理端控制器：操作/登录/运行日志分页、操作详情、traceId 链路聚合与概览统计（只读）。
 */
@Tag(name = "审计日志管理")
@RestController
@RequestMapping("/api/admin/logs")
public class AuditLogAdminInfraController implements InfrastructureController {

    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private final AuditLogAppService auditLogAdminService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造审计日志管理控制器。
     *
     * @param auditLogAdminService
     *        审计日志查询服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public AuditLogAdminInfraController(AuditLogAppService auditLogAdminService,
            TokenContextProvider tokenContextProvider) {
        this.auditLogAdminService = auditLogAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询操作日志。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param timeFrom
     *        起始时间（含）
     * @param timeTo
     *        截止时间（含）
     * @param userId
     *        操作人编码
     * @param module
     *        模块编码
     * @param action
     *        动作编码
     * @param result
     *        结果（SUCCESS/FAIL）
     * @param traceId
     *        链路追踪标识
     * @param keyword
     *        关键字（路径/操作人/模块/动作模糊匹配）
     * @return 操作日志分页响应
     */
    @Operation(summary = "分页查询操作日志")
    @AuditLog(module = "audit-log", action = "pageOperations", targetType = "operationLog",
            recordPolicy = AuditRecordPolicy.NEVER)
    @GetMapping("/operations")
    public ResponseEntity<OperationLogPageInfraResult> operations(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeTo,
            @RequestParam(required = false) String userId, @RequestParam(required = false) String module,
            @RequestParam(required = false) String action, @RequestParam(required = false) String result,
            @RequestParam(required = false) String traceId, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/logs/operations page={} size={} userId={} module={}", page, size,
                userId, module);
        OperationLogQueryDomainValueObj query = new OperationLogQueryDomainValueObj(page, size, timeFrom, timeTo,
                userId, module, action, result, traceId, keyword);
        PageResult<OperationAuditRecordDomainValueObj> pageResult = auditLogAdminService.pageOperations(query,
                currentUserId());
        return ResponseEntity
                .ok(new OperationLogPageInfraResult(pageResult.getRecords().stream().map(this::toResponse).toList(),
                        pageResult.getTotal(), pageResult.getPage(), pageResult.getSize()));
    }

    /**
     * 查询操作日志详情。
     *
     * @param id
     *        记录编码
     * @return 操作日志详情
     */
    @Operation(summary = "查询操作日志详情")
    @AuditLog(module = "audit-log", action = "operationDetail", targetType = "operationLog")
    @GetMapping("/operations/{id}")
    public ResponseEntity<OperationLogInfraResult> operationDetail(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/logs/operations/{id} id={}", id);
        OperationAuditRecordDomainValueObj record = auditLogAdminService.operationDetail(id, currentUserId());
        return ResponseEntity.ok(toResponse(record));
    }

    /**
     * 分页查询登录日志。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param timeFrom
     *        起始时间（含）
     * @param timeTo
     *        截止时间（含）
     * @param eventType
     *        事件类型
     * @param identifier
     *        登录标识模糊匹配
     * @param terminal
     *        终端类型
     * @param traceId
     *        链路追踪标识
     * @param keyword
     *        关键字（标识/用户名/失败原因模糊匹配）
     * @return 登录日志分页响应
     */
    @Operation(summary = "分页查询登录日志")
    @AuditLog(module = "audit-log", action = "pageLogins", targetType = "loginLog")
    @GetMapping("/logins")
    public ResponseEntity<LoginLogPageInfraResult> logins(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeTo,
            @RequestParam(required = false) String eventType, @RequestParam(required = false) String identifier,
            @RequestParam(required = false) String terminal, @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/logs/logins page={} size={} eventType={}", page, size, eventType);
        LoginLogQueryDomainValueObj query = new LoginLogQueryDomainValueObj(page, size, timeFrom, timeTo, eventType,
                identifier, terminal, traceId, keyword);
        PageResult<LoginAuditRecordDomainValueObj> result = auditLogAdminService.pageLogins(query, currentUserId());
        return ResponseEntity
                .ok(new LoginLogPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 分页查询运行日志。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param timeFrom
     *        起始时间（含）
     * @param timeTo
     *        截止时间（含）
     * @param level
     *        日志级别（WARN/ERROR）
     * @param service
     *        服务标识
     * @param traceId
     *        链路追踪标识
     * @param loggerKeyword
     *        Logger 名模糊匹配
     * @param messageKeyword
     *        消息/异常关键字模糊匹配
     * @return 运行日志分页响应
     */
    @Operation(summary = "分页查询运行日志")
    @AuditLog(module = "audit-log", action = "pageRuntime", targetType = "runtimeLog",
            recordPolicy = AuditRecordPolicy.NEVER)
    @GetMapping("/runtime")
    public ResponseEntity<RuntimeLogPageInfraResult> runtime(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeTo,
            @RequestParam(required = false) String level, @RequestParam(required = false) String service,
            @RequestParam(required = false) String traceId, @RequestParam(required = false) String loggerKeyword,
            @RequestParam(required = false) String messageKeyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/logs/runtime page={} size={} level={}", page, size, level);
        RuntimeLogQueryDomainValueObj query = new RuntimeLogQueryDomainValueObj(page, size, timeFrom, timeTo, level,
                service, traceId, loggerKeyword, messageKeyword);
        PageResult<RuntimeLogRecordDomainValueObj> result = auditLogAdminService.pageRuntime(query, currentUserId());
        return ResponseEntity
                .ok(new RuntimeLogPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 按 traceId 聚合链路视图（24 小时窗口内三类事件混排）。
     *
     * @param traceId
     *        链路追踪标识
     * @return 链路视图响应
     */
    @Operation(summary = "traceId 链路聚合视图")
    @AuditLog(module = "audit-log", action = "trace", targetType = "trace")
    @GetMapping("/trace")
    public ResponseEntity<AuditTraceInfraResult> trace(@RequestParam String traceId) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/logs/trace traceId={}", traceId);
        AuditTraceViewAppDto view = auditLogAdminService.trace(traceId, currentUserId());
        return ResponseEntity.ok(new AuditTraceInfraResult(view.traceId(), view.entries()));
    }

    /**
     * 当日概览统计。
     *
     * @return 统计响应
     */
    @Operation(summary = "当日概览统计")
    @AuditLog(module = "audit-log", action = "stats", targetType = "auditStats",
            recordPolicy = AuditRecordPolicy.NEVER)
    @GetMapping("/stats")
    public ResponseEntity<AuditStatsInfraResult> stats() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/logs/stats");
        AuditStatsAppDto result = auditLogAdminService.stats(currentUserId());
        return ResponseEntity.ok(new AuditStatsInfraResult(result.getOperationTotal(), result.getLoginSuccessCount(),
                result.getLoginFailCount(), result.getRuntimeErrorCount()));
    }

    /**
     * 近 N 天地域维度统计（按省/市聚合）。
     *
     * @param days
     *        天数窗口（1~90，越界截断）
     * @return 地域统计响应
     */
    @Operation(summary = "近 N 天地域维度统计")
    @AuditLog(module = "audit-log", action = "regionStats", targetType = "auditStats",
            recordPolicy = AuditRecordPolicy.NEVER)
    @GetMapping("/stats/region")
    public ResponseEntity<AuditRegionStatsInfraResult> regionStats(@RequestParam(defaultValue = "7") int days) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/logs/stats/region days={}", days);
        int boundedDays = Math.max(1, Math.min(days, 90));
        List<RegionStatAppDto> regionStats = auditLogAdminService.regionStats(boundedDays, currentUserId());
        return ResponseEntity.ok(new AuditRegionStatsInfraResult(
                regionStats.stream().map(dto -> new RegionStatInfraResult(dto.getProvince(), dto.getCity(),
                        dto.getOperationCount(), dto.getLoginCount(), dto.getUniqueIpCount(), dto.getErrorCount()))
                        .toList()));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private OperationLogInfraResult toResponse(OperationAuditRecordDomainValueObj record) {
        return new OperationLogInfraResult(record.id(), record.traceId(), record.occurredAt(), record.userId(),
                record.username(), record.module(), record.action(), record.method(), record.path(),
                record.targetType(), record.targetId(), record.paramsDigest(), record.result(), record.errorCode(),
                record.clientIp(), record.userAgent(), record.deviceId(), record.costMs());
    }

    private LoginLogInfraResult toResponse(LoginAuditRecordDomainValueObj record) {
        return new LoginLogInfraResult(record.id(), record.traceId(), record.occurredAt(), record.eventType(),
                record.identifier(), record.userId(), record.username(), record.sessionId(), record.terminal(),
                record.deviceId(), record.clientIp(), record.userAgent(), record.failReason());
    }

    private RuntimeLogInfraResult toResponse(RuntimeLogRecordDomainValueObj record) {
        return new RuntimeLogInfraResult(record.id(), record.occurredAt(), record.level(), record.traceId(),
                record.service(), record.logger(), record.thread(), record.message(), record.exception(),
                record.deviceId());
    }

}
