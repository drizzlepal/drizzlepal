package com.drizzlepal.domains.canvas.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 共享画布仓储。 */
public interface CanvasRepositoryDomainRepository extends DomainRepository {

    /**
     * 按 ID 查找画布。
     *
     * @param id 画布标识
     * @return 画布聚合
     */
    Optional<CanvasDomainAggregate> findById(CanvasIdDomainValueObj id);

    /**
     * 按期望版本更新画布。
     *
     * @param canvas          画布聚合
     * @param expectedVersion 期望版本
     * @return 更新后的画布
     */
    CanvasDomainAggregate update(CanvasDomainAggregate canvas, long expectedVersion);

}
