package com.drizzlepal.domains.port.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.domain.model.aggregate.Port;
import com.drizzlepal.domains.port.domain.model.enums.PortCategory;
import com.drizzlepal.domains.port.domain.model.enums.PortType;
import com.drizzlepal.domains.port.domain.model.valueobject.PortId;

/** 端口仓储。 */
public interface PortRepository extends DomainRepository {

    Port save(Port port);

    Optional<Port> findById(PortId id);

    PageResult<Port> page(Pageable pageable, String keyword, PortType type, PortCategory category, Boolean enabled);

    boolean existsByNameAndIdNot(String name, PortId id);

    void deleteById(PortId id);

    boolean existsByCode(String code);

    List<Port> findByCategory(PortCategory category);

    List<Port> findAll();

    Optional<Port> findByCode(String code);

}