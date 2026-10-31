package com.drizzlepal.domains.port.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;
import com.drizzlepal.domains.port.infrastructure.persistence.dataobject.PortInfraDataObj;

/** 端口装配器：领域对象与数据对象互转。 */
@Component
public class PortInfraAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        端口数据对象
     * @return 端口领域聚合，入参为空时返回 null
     */
    public PortDomainAggregate toDomain(PortInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        PortDomainAggregate port = new PortDomainAggregate(new PortIdDomainValueObj(dataObject.getId()),
                dataObject.getName(), dataObject.getCode(),
                com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum.valueOf(dataObject.getType()),
                com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum.valueOf(dataObject.getCategory()),
                dataObject.getConfigJson(), dataObject.getEnabled());
        port.setCreatedBy(dataObject.getCreatedBy());
        port.setUpdatedBy(dataObject.getUpdatedBy());
        port.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        port.setDeletedBy(dataObject.getDeletedBy());
        port.setCreatedAt(dataObject.getCreatedAt());
        port.setUpdatedAt(dataObject.getUpdatedAt());
        port.setDeletedAt(dataObject.getDeletedAt());
        return port;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param port
     *        端口领域聚合
     * @return 端口数据对象
     */
    public PortInfraDataObj toDataObject(PortDomainAggregate port) {
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId(port.getId().getValue());
        dataObject.setName(port.getName());
        dataObject.setType(port.getType().name());
        dataObject.setCategory(port.getCategory().name());
        dataObject.setConfigJson(port.getConfigJson());
        dataObject.setEnabled(port.getEnabled());
        return dataObject;
    }
}