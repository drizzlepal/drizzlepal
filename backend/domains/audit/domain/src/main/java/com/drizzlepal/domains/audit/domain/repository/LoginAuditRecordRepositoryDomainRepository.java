package com.drizzlepal.domains.audit.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 认证审计记录仓储。
 */
public interface LoginAuditRecordRepositoryDomainRepository extends DomainRepository {

    /**
     * 批量落库（幂等：按 id 覆盖）。
     *
     * @param records
     *        待落库记录
     */
    void saveAll(List<LoginAuditRecordDomainValueObj> records);

    /**
     * 按编码查详情。
     *
     * @param id
     *        记录编码
     * @return 记录（不存在返回空）
     */
    Optional<LoginAuditRecordDomainValueObj> findById(LoginAuditIdDomainValueObj id);

    /**
     * 分页查询（occurred_at 倒序）。
     *
     * @param query
     *        查询条件
     * @return 分页结果
     */
    PageResult<LoginAuditRecordDomainValueObj> page(LoginLogQueryDomainValueObj query);

    /**
     * 按链路标识查询时间范围内的事件（occurred_at 正序）。
     *
     * @param traceId
     *        链路追踪标识
     * @param from
     *        起始时间（含）
     * @param to
     *        结束时间（含）
     * @return 事件列表
     */
    List<LoginAuditRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to);

    /**
     * 统计起始时间以来各认证事件类型的数量。
     *
     * @param since
     *        起始时间（含）
     * @return eventType → count
     */
    Map<String, Long> countByEventSince(LocalDateTime since);

    /**
     * 统计起始时间以来按（省, 市）聚合的登录量（省非空行，其余计数恒为 0）。
     *
     * @param since
     *        起始时间（含）
     * @return 地域统计行（按城市无序，排序由应用层处理）
     */
    List<RegionStatDomainValueObj> regionStatsSince(LocalDateTime since);

    /**
     * 清理阈值之前的历史日志（物理删除）。
     *
     * @param threshold
     *        阈值时间（不含）
     * @return 删除行数
     */
    long deleteOccurredBefore(LocalDateTime threshold);
}
