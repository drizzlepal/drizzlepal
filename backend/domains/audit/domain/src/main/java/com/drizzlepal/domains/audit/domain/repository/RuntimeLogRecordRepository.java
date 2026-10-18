package com.drizzlepal.domains.audit.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.audit.domain.model.RuntimeLogRecord;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogId;
import com.drizzlepal.domains.audit.domain.query.RuntimeLogQuery;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.structure.PageResult;

/**
 * 运行日志记录仓储。
 */
public interface RuntimeLogRecordRepository extends DomainRepository<RuntimeLogRecord, RuntimeLogId> {

    /**
     * 批量落库。
     *
     * @param records
     *        待落库记录
     */
    void saveAll(List<RuntimeLogRecord> records);

    /**
     * 按主键查详情。
     *
     * @param id
     *        主键
     * @return 记录（不存在返回空）
     */
    Optional<RuntimeLogRecord> findById(RuntimeLogId id);

    /**
     * 分页查询（occurred_at 倒序）。
     *
     * @param query
     *        查询条件
     * @return 分页结果
     */
    PageResult<RuntimeLogRecord> page(RuntimeLogQuery query);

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
    List<RuntimeLogRecord> findByTraceId(String traceId, LocalDateTime from, LocalDateTime to);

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
}
