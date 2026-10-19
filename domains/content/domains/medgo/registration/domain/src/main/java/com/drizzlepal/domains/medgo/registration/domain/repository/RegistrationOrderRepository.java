package com.drizzlepal.domains.medgo.registration.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrder;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderId;

public interface RegistrationOrderRepository extends DomainRepository<RegistrationOrder, RegistrationOrderId> {

    RegistrationOrder save(RegistrationOrder order);

    Optional<RegistrationOrder> findById(RegistrationOrderId id);

    /** 按排班标识查询指定状态的挂号单列表。 */
    List<RegistrationOrder> findByShiftIdAndStatusIn(String shiftId, List<RegistrationStatus> statuses);

}