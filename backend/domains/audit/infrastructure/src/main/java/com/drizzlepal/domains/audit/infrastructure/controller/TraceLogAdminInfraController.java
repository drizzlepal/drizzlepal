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

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.logging.sink.RecordPolicy;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionIpStatAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.service.TraceLogAppService;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditRegionStatsInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditStatsInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditTraceInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditPageInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.AuditInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.OperationLogPageInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.OperationLogInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RegionStatInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RegionIpStatInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RegionIpStatPageInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RuntimeLogPageInfraResult;
import com.drizzlepal.domains.audit.infrastructure.controller.response.RuntimeLogInfraResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 审计日志管理端控制器：操作/审计/运行日志分页、操作详情、traceId 链路聚合与概览统计（只读）。
 */
@Tag(name = "审计日志管理")
@RestController
@RequestMapping("/api/admin/logs")
public class TraceLogAdminInfraController implements InfrastructureController {

    /**
     * 时间格式模式
     */
    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /**
     * 审计日志查询服务
     */
    private final TraceLogAppService traceLogAdminService;

    /**
     * 令牌上下文提供者
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造审计日志管理控制器。
     *
     * @param traceLogAdminService 审计日志查询服务
     * @param tokenContextProvider 令牌上下文提供者
     */
    public TraceLogAdminInfraController(TraceLogAppService traceLogAdminService,
            TokenContextProvider tokenContextProvider) {
        this.traceLogAdminService = traceLogAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询操作日志。
     *
     * @param page     页码
     * @param size     每页数量
     * @param timeFrom 起始时间（含）
     * @param timeTo   截止时间（含）
     * @param userId   操作人编码
     * @param module   模块编码
     * @param action   动作编码
     * @param result   结果（SUCCESS/FAIL）
     * @param traceId  链路追踪标识
     * @param keyword  关键字（路径/操作人/模块/动作模糊匹配）
     * @return 操作日志分页响应
     */
    @Operation(summary = "分页查询操作日志")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/operations")
    @RequirePermission("api.admin.logs.operations.page")
    public ResponseEntity<OperationLogPageInfraResult> operations(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeTo,
            @RequestParam(required = false) String userId, @RequestParam(required = false) String module,
            @RequestParam(required = false) String action, @RequestParam(required = false) String result,
            @RequestParam(required = false) String traceId, @RequestParam(required = false) String keyword) {
        OperationLogQueryDomainValueObj query = new OperationLogQueryDomainValueObj(page, size, timeFrom, timeTo,
                userId, module, action, result, traceId, keyword);
        PageResult<OperationAuditRecordDomainValueObj> pageResult = traceLogAdminService.pageOperations(query,
                currentUserId());
        return ResponseEntity
                .ok(new OperationLogPageInfraResult(pageResult.getRecords().stream().map(this::toResponse).toList(),
                        pageResult.getTotal(), pageResult.getPage(), pageResult.getSize()));
    }

    /**
     * 查询操作日志详情。
     *
     * @param id 记录编码
     * @return 操作日志详情
     */
    @Operation(summary = "查询操作日志详情")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/operations/{id}")
    @RequirePermission("api.admin.logs.operations.detail")
    public ResponseEntity<OperationLogInfraResult> operationDetail(@PathVariable String id) {
        OperationAuditRecordDomainValueObj record = traceLogAdminService.operationDetail(id, currentUserId());
        return ResponseEntity.ok(toResponse(record));
    }

    /**
     * 分页查询审计日志。
     *
     * @param page       页码
     * @param size       每页数量
     * @param timeFrom   起始时间（含）
     * @param timeTo     截止时间（含）
     * @param eventType  事件类型
     * @param identifier 审计标识模糊匹配
     * @param terminal   终端类型
     * @param traceId    链路追踪标识
     * @param keyword    关键字（标识/用户名/失败原因模糊匹配）
     * @return 审计日志分页响应
     */
    @Operation(summary = "分页查询审计日志")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/logins")
    @RequirePermission("api.admin.logs.logins.page")
    public ResponseEntity<AuditPageInfraResult> logins(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeTo,
            @RequestParam(required = false) String eventType, @RequestParam(required = false) String identifier,
            @RequestParam(required = false) String terminal, @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String keyword) {
        AuditQueryDomainValueObj query = new AuditQueryDomainValueObj(page, size, timeFrom, timeTo, eventType,
                identifier, terminal, traceId, keyword);
        PageResult<AuthAuditRecordDomainValueObj> result = traceLogAdminService.pageAuthAudits(query, currentUserId());
        return ResponseEntity
                .ok(new AuditPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 分页查询运行日志。
     *
     * @param page           页码
     * @param size           每页数量
     * @param timeFrom       起始时间（含）
     * @param timeTo         截止时间（含）
     * @param level          日志级别（WARN/ERROR）
     * @param service        服务标识
     * @param traceId        链路追踪标识
     * @param loggerKeyword  Logger 名模糊匹配
     * @param messageKeyword 消息/异常关键字模糊匹配
     * @return 运行日志分页响应
     */
    @Operation(summary = "分页查询运行日志")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/runtime")
    @RequirePermission("api.admin.logs.runtime.page")
    public ResponseEntity<RuntimeLogPageInfraResult> runtime(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = TIME_PATTERN) LocalDateTime timeTo,
            @RequestParam(required = false) String level, @RequestParam(required = false) String service,
            @RequestParam(required = false) String traceId, @RequestParam(required = false) String loggerKeyword,
            @RequestParam(required = false) String messageKeyword) {

        RuntimeLogQueryDomainValueObj query = new RuntimeLogQueryDomainValueObj(page, size, timeFrom, timeTo, level,
                service, traceId, loggerKeyword, messageKeyword);
        PageResult<RuntimeLogRecordDomainValueObj> result = traceLogAdminService.pageRuntime(query, currentUserId());
        return ResponseEntity
                .ok(new RuntimeLogPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 按 traceId 聚合链路视图（24 小时窗口内三类事件混排）。
     *
     * @param traceId 链路追踪标识
     * @return 链路视图响应
     */
    @Operation(summary = "traceId 链路聚合视图")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/trace")
    @RequirePermission("api.admin.logs.trace")
    public ResponseEntity<AuditTraceInfraResult> trace(@RequestParam String traceId) {

        AuditTraceViewAppDto view = traceLogAdminService.trace(traceId, currentUserId());
        return ResponseEntity.ok(new AuditTraceInfraResult(view.getTraceId(), view.getEntries()));
    }

    /**
     * 当日概览统计。
     *
     * @return 统计响应
     */
    @Operation(summary = "当日概览统计")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/stats")
    @RequirePermission("api.admin.logs.stats")
    public ResponseEntity<AuditStatsInfraResult> stats() {

        AuditStatsAppDto result = traceLogAdminService.stats(currentUserId());
        return ResponseEntity.ok(new AuditStatsInfraResult(result.getOperationTotal(), result.getAuditSuccessCount(),
                result.getAuditFailCount(), result.getRuntimeErrorCount()));
    }

    /**
     * 近 N 天地域维度统计（按省/市聚合）。
     *
     * @param days 天数窗口（1~90，越界截断）
     * @return 地域统计响应
     */
    @Operation(summary = "近 N 天地域维度统计")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/stats/region")
    @RequirePermission("api.admin.logs.stats")
    public ResponseEntity<AuditRegionStatsInfraResult> regionStats(@RequestParam(defaultValue = "7") int days) {

        int boundedDays = Math.max(1, Math.min(days, 90));
        List<RegionStatAppDto> regionStats = traceLogAdminService.regionStats(boundedDays, currentUserId());
        return ResponseEntity.ok(new AuditRegionStatsInfraResult(regionStats
                .stream().map(dto -> new RegionStatInfraResult(dto.getProvince(), dto.getCity(),
                        dto.getOperationCount(), dto.getAuditCount(), dto.getUniqueIpCount(), dto.getErrorCount()))
                .toList()));
    }

    /**
     * 获取指定省份/城市的 IP 列表（操作日志 + 审计日志合并去重，按出现频次倒序）。
     *
     * @param province 省份（必填）
     * @param city     城市（可选）
     * @param days     天数窗口（1~90）
     * @param keyword  IP 关键字搜索（可选）
     * @param page     页码（默认 1）
     * @param size     每页数量（默认 20，最大 100）
     * @return IP 统计分页响应
     */
    @Operation(summary = "获取指定省份/城市的 IP 列表")
    @TraceLog(recordPolicy = RecordPolicy.NEVER)
    @GetMapping("/stats/region/ips")
    @RequirePermission("api.admin.logs.stats")
    public ResponseEntity<RegionIpStatPageInfraResult> regionIpStats(
            @RequestParam String province,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {

        int boundedDays = Math.max(1, Math.min(days, 90));
        int boundedPage = Math.max(1, page);
        int boundedSize = Math.min(Math.max(1, size), 100);
        PageResult<RegionIpStatAppDto> ipStats = traceLogAdminService.regionIpStats(province, city, boundedDays, keyword,
                boundedPage, boundedSize, currentUserId());
        return ResponseEntity.ok(new RegionIpStatPageInfraResult(ipStats.getRecords().stream()
                .map(dto -> new RegionIpStatInfraResult(dto.getIp(), dto.getProvince(), dto.getCity(),
                        dto.getOperationCount(), dto.getAuditCount(), dto.getErrorCount(), dto.getLastOccurredAt()))
                .toList(), ipStats.getTotal(), ipStats.getPage(), ipStats.getSize()));
    }

    /**
     * 获取当前用户 ID。
     *
     * @return 当前用户 ID
     */
    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    /**
     * 转换操作日志。
     *
     * @param record 操作日志记录
     * @return 操作日志响应
     */
    private OperationLogInfraResult toResponse(OperationAuditRecordDomainValueObj record) {
        return new OperationLogInfraResult(record.getId(), record.getTraceId(), record.getOccurredAt(),
                record.getUserId(), record.getUsername(), record.getModule(), record.getAction(), record.getMethod(),
                record.getPath(), record.getParamsDigest(), record.getResult(), record.getErrorCode(),
                record.getClientIp(), record.getUserAgent(), record.getDeviceId(), record.getCostMs());
    }

    /**
     * 转换审计日志。
     *
     * @param record 审计日志记录
     * @return 审计日志响应
     */
    private AuditInfraResult toResponse(AuthAuditRecordDomainValueObj record) {
        return new AuditInfraResult(record.getId(), record.getTraceId(), record.getOccurredAt(),
                record.getEventType(), record.getIdentifier(), record.getUserId(), record.getUsername(),
                record.getSessionId(), record.getTerminal(), record.getDeviceId(), record.getClientIp(),
                record.getUserAgent(), record.getFailReason(), record.getResourceId(), record.getResult(),
                record.getDetail());
    }

    /**
     * 转换运行日志。
     *
     * @param record 运行日志记录
     * @return 运行日志响应
     */
    private RuntimeLogInfraResult toResponse(RuntimeLogRecordDomainValueObj record) {
        return new RuntimeLogInfraResult(record.getId(), record.getOccurredAt(), record.getLevel(), record.getTraceId(),
                record.getService(), record.getLogger(), record.getThread(), record.getMessage(), record.getException(),
                record.getDeviceId());
    }

}
