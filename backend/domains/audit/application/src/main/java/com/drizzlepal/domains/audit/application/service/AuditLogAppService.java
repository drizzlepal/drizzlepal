package com.drizzlepal.domains.audit.application.service;

import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecord;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQuery;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecord;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQuery;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQuery;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecord;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计日志管理端查询应用服务：操作日志/登录日志/运行日志分页、详情、链路聚合与概览统计。
 *
 * <p>
 * 动作级权限沿用 {@code api.admin.logs.*} 资源编码，入口统一经授权端口校验。
 * </p>
 */
public interface AuditLogAppService extends ApplicationService {

    /**
     * 分页查询操作日志。
     *
     * @param query  查询条件
     * @param userId 当前用户编码
     * @return 操作日志分页结果
     */
    PageResult<OperationAuditRecord> pageOperations(OperationLogQuery query, String userId);

    /**
     * 查询操作日志详情。
     *
     * @param id     记录编码
     * @param userId 当前用户编码
     * @return 操作日志记录
     */
    OperationAuditRecord operationDetail(String id, String userId);

    /**
     * 分页查询登录日志。
     *
     * @param query  查询条件
     * @param userId 当前用户编码
     * @return 登录日志分页结果
     */
    PageResult<LoginAuditRecord> pageLogins(LoginLogQuery query, String userId);

    /**
     * 分页查询运行日志。
     *
     * @param query  查询条件
     * @param userId 当前用户编码
     * @return 运行日志分页结果
     */
    PageResult<RuntimeLogRecord> pageRuntime(RuntimeLogQuery query, String userId);

    /**
     * 按 traceId 聚合操作/认证/运行日志，构建链路视图（时间正序）。
     *
     * @param traceId 链路追踪标识
     * @param userId  当前用户编码
     * @return 链路视图
     */
    AuditTraceViewAppDto trace(String traceId, String userId);

    /**
     * 当日概览统计。
     *
     * @param userId 当前用户编码
     * @return 统计结果
     */
    AuditStatsAppDto stats(String userId);
}
