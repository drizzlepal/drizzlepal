package com.drizzlepal.domains.audit.application.admin;

import com.drizzlepal.domains.audit.application.admin.result.AuditStatsResult;
import com.drizzlepal.domains.audit.application.admin.result.AuditTraceView;
import com.drizzlepal.domains.audit.domain.model.LoginAuditRecord;
import com.drizzlepal.domains.audit.domain.model.OperationAuditRecord;
import com.drizzlepal.domains.audit.domain.model.RuntimeLogRecord;
import com.drizzlepal.domains.audit.domain.query.LoginLogQuery;
import com.drizzlepal.domains.audit.domain.query.OperationLogQuery;
import com.drizzlepal.domains.audit.domain.query.RuntimeLogQuery;
import com.drizzlepal.domains.common.domain.structure.PageResult;

/**
 * 审计日志管理端查询应用服务：操作日志/登录日志/运行日志分页、详情、链路聚合与概览统计。
 *
 * <p>
 * 动作级权限沿用 {@code api.admin.logs.*} 资源编码，入口统一经授权端口校验。
 * </p>
 */
public interface AuditLogAdminService {

    /**
     * 分页查询操作日志。
     *
     * @param query
     *        查询条件
     * @param userId
     *        当前用户编码
     * @return 操作日志分页结果
     */
    PageResult<OperationAuditRecord> pageOperations(OperationLogQuery query, String userId);

    /**
     * 查询操作日志详情。
     *
     * @param id
     *        记录编码
     * @param userId
     *        当前用户编码
     * @return 操作日志记录
     */
    OperationAuditRecord operationDetail(String id, String userId);

    /**
     * 分页查询登录日志。
     *
     * @param query
     *        查询条件
     * @param userId
     *        当前用户编码
     * @return 登录日志分页结果
     */
    PageResult<LoginAuditRecord> pageLogins(LoginLogQuery query, String userId);

    /**
     * 分页查询运行日志。
     *
     * @param query
     *        查询条件
     * @param userId
     *        当前用户编码
     * @return 运行日志分页结果
     */
    PageResult<RuntimeLogRecord> pageRuntime(RuntimeLogQuery query, String userId);

    /**
     * 按 traceId 聚合操作/认证/运行日志，构建链路视图（时间正序）。
     *
     * @param traceId
     *        链路追踪标识
     * @param userId
     *        当前用户编码
     * @return 链路视图
     */
    AuditTraceView trace(String traceId, String userId);

    /**
     * 当日概览统计。
     *
     * @param userId
     *        当前用户编码
     * @return 统计结果
     */
    AuditStatsResult stats(String userId);
}
