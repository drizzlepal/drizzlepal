package com.drizzlepal.domains.medgo.staffing.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;

public interface DoctorRepositoryDomainRepository extends DomainRepository {

    /** 保存医生。 */
    DoctorDomainAggregate save(DoctorDomainAggregate doctor);

    /** 按 ID 查找医生。 */
    Optional<DoctorDomainAggregate> findById(DoctorIdDomainValueObj id);

    /** 按 ID 删除医生。 */
    void deleteById(DoctorIdDomainValueObj id);

}