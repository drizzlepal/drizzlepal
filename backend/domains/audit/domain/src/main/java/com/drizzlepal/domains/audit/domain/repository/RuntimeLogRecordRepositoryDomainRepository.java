package com.drizzlepal.domains.audit.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/**
 * 运行日志记录仓储。
 */
public interface RuntimeLogRecordRepositoryDomainRepository extends DomainRepository {

    /**
     * 批量落库。
     *
     * @param records
     *        待落库记录
     */
    void saveAll(List<RuntimeLogRecordDomainValueObj> records);

    /**
     * 按主键查详情。
     *
     * @param id
     *        主键
     * @return 记录（不存在返回空）
     */
    Optional<RuntimeLogRecordDomainValueObj> findById(RuntimeLogIdDomainValueObj id);

    /**
     * 分页查询（occurred_at 倒序）。
     *
     * @param query
     *        查询条件
     * @return 分页结果
     */
    PageResult<RuntimeLogRecordDomainValueObj> page(RuntimeLogQueryDomainValueObj query);

    /**
     * 按链路标识查询时间范围内的日志（occurred_at 正序）。
     *
     * @param traceId
     *        链路追踪标识
     * @param from
     *        起始时间（含）
     * @param to
     *        结束时间（含）
     * @return 日志列表
     */
    List<RuntimeLogRecordDomainValueObj> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to);

    /**
     * 统计起始时间以来的 ERROR 日志数量。
     *
     * @param since
     *        起始时间（含）
     * @return ERROR 日志数量
     */
    long countErrorSince(LocalDateTime since);

    /**
     * 清理阈值之前的历史日志（物理删除）。
     *
     * @param threshold
     *        阈值时间（不含）
     * @return 删除行数
     */
    long deleteOccurredBefore(LocalDateTime threshold);

    /**
     * 创建未来分区（默认向前 3 个月）。
     *
     * @param monthsAhead 向前创建的月数
     * @return 创建的分区数
     */
    long createFuturePartitions(int monthsAhead);

    /**
     * 分离过期分区（保留期之外的分区 DETACH，数据保留可后续归档/删除）。
     *
     * @param retentionMonths 保留月数
     * @return 分离的分区数
     */
    long detachOldPartitions(int retentionMonths);
}
