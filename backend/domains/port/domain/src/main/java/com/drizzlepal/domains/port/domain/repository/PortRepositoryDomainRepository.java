package com.drizzlepal.domains.port.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;

/** 端口仓储。 */
public interface PortRepositoryDomainRepository extends DomainRepository {

    PortDomainAggregate save(PortDomainAggregate port);

    Optional<PortDomainAggregate> findById(PortIdDomainValueObj id);

    PageResult<PortDomainAggregate> page(Pageable pageable, String keyword, PortTypeDomainEnum type,
            PortCategoryDomainEnum category, Boolean enabled);

    boolean existsByNameAndIdNot(String name, PortIdDomainValueObj id);

    void deleteById(PortIdDomainValueObj id);

    boolean existsByCode(String code);

    List<PortDomainAggregate> findByCategory(PortCategoryDomainEnum category);

    List<PortDomainAggregate> findAll();

    Optional<PortDomainAggregate> findByCode(String code);

}