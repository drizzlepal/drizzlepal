package com.drizzlepal.domains.canvas.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.canvas.domain.exception.CanvasVersionConflictExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.canvas.domain.repository.CanvasRepositoryDomainRepository;
import com.drizzlepal.domains.canvas.infrastructure.assembler.CanvasInfraAssembler;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasInfraDataObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.mapper.CanvasInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 共享画布仓储实现。 */
@Repository
public class CanvasInfraRepository extends BaseMybatisPlusRepository<CanvasInfraMapper, CanvasInfraDataObj>
        implements CanvasRepositoryDomainRepository {

    /** 画布装配器。 */
    private final CanvasInfraAssembler assembler;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造共享画布仓储实现。
     *
     * @param mapper               画布 Mapper
     * @param assembler            画布装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public CanvasInfraRepository(CanvasInfraMapper mapper, CanvasInfraAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public Optional<CanvasDomainAggregate> findById(CanvasIdDomainValueObj id) {
        return Optional.ofNullable(mapper.selectActiveById(id.getValue())).map(assembler::toDomain);
    }

    @Override
    public CanvasDomainAggregate update(CanvasDomainAggregate canvas, long expectedVersion) {
        CanvasInfraDataObj dataObject = assembler.toDataObject(canvas);
        LocalDateTime now = LocalDateTime.now();
        String operatorId = currentOperatorId();
        int affected = mapper.updateWithVersion(dataObject.getId(), dataObject.getSceneJson(),
                dataObject.getVersion(), operatorId, now, expectedVersion);
        if (affected == 0) {
            long currentVersion = Optional.ofNullable(mapper.selectActiveById(dataObject.getId()))
                    .map(CanvasInfraDataObj::getVersion).orElse(0L);
            throw new CanvasVersionConflictExceptionDomainException(dataObject.getId(), expectedVersion,
                    currentVersion);
        }
        canvas.setUpdatedBy(operatorId);
        canvas.setUpdatedAt(now);
        return canvas;
    }

    private String currentOperatorId() {
        return tokenContextProvider.getUserId().orElse(null);
    }

}
