package com.drizzlepal.domains.canvas.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasAssetDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 画布图片资产仓储。 */
public interface CanvasAssetRepositoryDomainRepository extends DomainRepository {

    /**
     * 保存资产。
     *
     * @param asset 资产元数据
     * @return 保存后的资产
     */
    CanvasAssetDomainValueObj save(CanvasAssetDomainValueObj asset);

    /**
     * 按 ID 查找资产。
     *
     * @param id 资产标识
     * @return 资产元数据
     */
    Optional<CanvasAssetDomainValueObj> findById(String id);

}
