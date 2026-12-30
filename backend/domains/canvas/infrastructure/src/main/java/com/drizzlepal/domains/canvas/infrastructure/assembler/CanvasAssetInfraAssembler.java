package com.drizzlepal.domains.canvas.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasAssetDomainValueObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasAssetInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 画布图片资产基础设施装配器。 */
@Component
public class CanvasAssetInfraAssembler implements InfrastructureAssembler {

    /**
     * 领域对象转数据对象。
     *
     * @param domain 资产元数据
     * @return 资产数据对象
     */
    public CanvasAssetInfraDataObj toDataObject(CanvasAssetDomainValueObj domain) {
        CanvasAssetInfraDataObj dataObject = new CanvasAssetInfraDataObj();
        dataObject.setId(domain.getId());
        dataObject.setObjectKey(domain.getObjectKey());
        dataObject.setFileName(domain.getFileName());
        dataObject.setMimeType(domain.getMimeType());
        dataObject.setSizeBytes(domain.getSizeBytes());
        return dataObject;
    }

    /**
     * 数据对象转领域对象。
     *
     * @param dataObject 资产数据对象
     * @return 资产元数据
     */
    public CanvasAssetDomainValueObj toDomain(CanvasAssetInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new CanvasAssetDomainValueObj(dataObject.getId(), dataObject.getObjectKey(), dataObject.getFileName(),
                dataObject.getMimeType(), dataObject.getSizeBytes(), dataObject.getCreatedAt());
    }

}
