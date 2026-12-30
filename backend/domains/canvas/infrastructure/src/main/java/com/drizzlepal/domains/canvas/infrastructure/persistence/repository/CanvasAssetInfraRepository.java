package com.drizzlepal.domains.canvas.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasAssetDomainValueObj;
import com.drizzlepal.domains.canvas.domain.repository.CanvasAssetRepositoryDomainRepository;
import com.drizzlepal.domains.canvas.infrastructure.assembler.CanvasAssetInfraAssembler;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasAssetInfraDataObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.mapper.CanvasAssetInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 画布图片资产仓储实现。 */
@Repository
public class CanvasAssetInfraRepository
        extends BaseMybatisPlusRepository<CanvasAssetInfraMapper, CanvasAssetInfraDataObj>
        implements CanvasAssetRepositoryDomainRepository {

    /** 资产装配器。 */
    private final CanvasAssetInfraAssembler assembler;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造画布图片资产仓储实现。
     *
     * @param mapper               资产 Mapper
     * @param assembler            资产装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public CanvasAssetInfraRepository(CanvasAssetInfraMapper mapper, CanvasAssetInfraAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public CanvasAssetDomainValueObj save(CanvasAssetDomainValueObj asset) {
        CanvasAssetInfraDataObj dataObject = assembler.toDataObject(asset);
        saveOrUpdate(dataObject);
        return assembler.toDomain(dataObject);
    }

    @Override
    public Optional<CanvasAssetDomainValueObj> findById(String id) {
        return Optional.ofNullable(mapper.selectActiveById(id)).map(assembler::toDomain);
    }

    @Override
    protected void beforeCreate(CanvasAssetInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(CanvasAssetInfraDataObj existed, CanvasAssetInfraDataObj current,
            LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
