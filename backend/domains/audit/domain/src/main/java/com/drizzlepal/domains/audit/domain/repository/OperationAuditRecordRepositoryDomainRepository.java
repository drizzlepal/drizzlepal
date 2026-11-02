package com.drizzlepal.domains.audit.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 操作审计记录仓储。
 */
public interface OperationAuditRecordRepositoryDomainRepository extends DomainRepository {

    /**
     * 批量落库（幂等：按 id 覆盖）。
     *
     * @param records
     *        待落库记录
     */
    void saveAll(List<OperationAuditRecordDomainValueObj> records);

    /**
     * 按编码查详情。
     *
     * @param id
     *        记录编码
     * @return 记录（不存在返回空）
     */
    Optional<OperationAuditRecordDomainValueObj> findById(OperationAuditIdDomainValueObj id);

    /**
     * 分页查询（occurred_at 倒序）。
     *
     * @param query
     *        查询条件
     * @return 分页结果
     */
    PageResult<OperationAuditRecordDomainValueObj> page(OperationLogQueryDomainValueObj query);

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
    List<OperationAuditRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to);

    /**
     * 统计起始时间以来各结果（SUCCESS/FAIL）的数量。
     *
     * @param since
     *        起始时间（含）
     * @return result → count
     */
    Map<String, Long> countByResultSince(LocalDateTime since);

    /**
     * 统计起始时间以来按（省, 市）聚合的地域分布（省非空行，loginCount 恒为 0）。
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
