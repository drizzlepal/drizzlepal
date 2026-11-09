package com.drizzlepal.domains.medgo.registration.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrderDomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;

public interface RegistrationOrderRepositoryDomainRepository extends DomainRepository {

    /** 保存挂号单。 */
    RegistrationOrderDomainAggregate save(RegistrationOrderDomainAggregate order);

    /** 按 ID 查找挂号单。 */
    Optional<RegistrationOrderDomainAggregate> findById(RegistrationOrderIdDomainValueObj id);

    /** 按排班标识查询指定状态的挂号单列表。 */
    List<RegistrationOrderDomainAggregate> findByShiftIdAndStatusIn(String shiftId,
            List<RegistrationStatusDomainEnum> statuses);

    /** 分页查询用户挂号单。 */
    PageResult<RegistrationOrderDomainAggregate> listBySession(String sessionId,
            Set<RegistrationStatusDomainEnum> statuses, LocalDate dateFrom, int page, int size);

    /** 管理端分页查询挂号单。 */
    PageResult<RegistrationOrderDomainAggregate> page(String keyword, RegistrationStatusDomainEnum status,
            String deptId, LocalDate dateFrom, int page, int size);

}