package com.drizzlepal.domains.medgo.registration.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrder;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderId;

public interface RegistrationOrderRepository extends DomainRepository {

    RegistrationOrder save(RegistrationOrder order);

    Optional<RegistrationOrder> findById(RegistrationOrderId id);

    /** 按排班标识查询指定状态的挂号单列表。 */
    List<RegistrationOrder> findByShiftIdAndStatusIn(String shiftId, List<RegistrationStatus> statuses);

    /** 分页查询用户挂号单。 */
    PageResult<RegistrationOrder> listBySession(String sessionId, Set<RegistrationStatus> statuses, LocalDate dateFrom,
            int page, int size);

    /** 管理端分页查询挂号单。 */
    PageResult<RegistrationOrder> page(String keyword, RegistrationStatus status, String deptId, LocalDate dateFrom,
            int page, int size);

}