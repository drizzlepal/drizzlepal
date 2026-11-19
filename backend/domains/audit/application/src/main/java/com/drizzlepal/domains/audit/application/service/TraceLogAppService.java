package com.drizzlepal.domains.audit.application.service;

import java.util.List;

import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditTraceViewAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionIpStatAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计日志管理端查询应用服务：操作日志/审计日志/运行日志分页、详情、链路聚合与概览统计。
 *
 * <p>
 * 动作级权限沿用 {@code api.admin.logs.*} 资源编码，入口统一经授权端口校验。
 * </p>
 */
public interface TraceLogAppService extends ApplicationService {

    /**
     * 分页查询操作日志。
     *
     * @param query  查询条件
     * @param userId 当前用户编码
     * @return 操作日志分页结果
     */
    PageResult<OperationAuditRecordDomainValueObj> pageOperations(OperationLogQueryDomainValueObj query, String userId);

    /**
     * 查询操作日志详情。
     *
     * @param id     记录编码
     * @param userId 当前用户编码
     * @return 操作日志记录
     */
    OperationAuditRecordDomainValueObj operationDetail(String id, String userId);

    /**
     * 分页查询审计日志。
     *
     * @param query  查询条件
     * @param userId 当前用户编码
     * @return 审计日志分页结果
     */
    PageResult<AuthAuditRecordDomainValueObj> pageAuthAudits(AuditQueryDomainValueObj query, String userId);

    /**
     * 分页查询运行日志。
     *
     * @param query  查询条件
     * @param userId 当前用户编码
     * @return 运行日志分页结果
     */
    PageResult<RuntimeLogRecordDomainValueObj> pageRuntime(RuntimeLogQueryDomainValueObj query, String userId);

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

    /**
     * 近 N 天地域维度统计（按省/市聚合操作/审计/独立 IP/错误计数，操作次数倒序）。
     *
     * @param days   天数窗口（1~90）
     * @param userId 当前用户编码
     * @return 地域统计行列表
     */
    List<RegionStatAppDto> regionStats(int days, String userId);

    /**
     * 获取指定省份/城市的 IP 列表（操作日志 + 审计日志合并去重，按出现频次倒序）。
     *
     * @param province 省份（必填）
     * @param city     城市（可选）
     * @param days     天数窗口（1~90）
     * @param keyword  IP 关键字搜索（可选）
     * @param page     页码
     * @param size     每页数量
     * @param userId   当前用户编码
     * @return IP 统计分页结果
     */
    PageResult<RegionIpStatAppDto> regionIpStats(String province, String city, int days, String keyword,
            int page, int size, String userId);

}