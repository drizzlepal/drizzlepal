package com.drizzlepal.domains.canvas.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 共享画布基础设施装配器。 */
@Component
public class CanvasInfraAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject 画布数据对象
     * @return 画布聚合
     */
    public CanvasDomainAggregate toDomain(CanvasInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        CanvasDomainAggregate canvas = new CanvasDomainAggregate(new CanvasIdDomainValueObj(dataObject.getId()),
                dataObject.getSceneJson(), dataObject.getVersion());
        canvas.setCreatedAt(dataObject.getCreatedAt());
        canvas.setUpdatedAt(dataObject.getUpdatedAt());
        canvas.setCreatedBy(dataObject.getCreatedBy());
        canvas.setUpdatedBy(dataObject.getUpdatedBy());
        canvas.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        canvas.setDeletedBy(dataObject.getDeletedBy());
        canvas.setDeletedAt(dataObject.getDeletedAt());
        return canvas;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param canvas 画布聚合
     * @return 画布数据对象
     */
    public CanvasInfraDataObj toDataObject(CanvasDomainAggregate canvas) {
        CanvasInfraDataObj dataObject = new CanvasInfraDataObj();
        dataObject.setId(canvas.getId().getValue());
        dataObject.setSceneJson(canvas.getSceneJson());
        dataObject.setVersion(canvas.getVersion());
        return dataObject;
    }

}
