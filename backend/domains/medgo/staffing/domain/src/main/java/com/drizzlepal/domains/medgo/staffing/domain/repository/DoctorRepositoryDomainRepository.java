package com.drizzlepal.domains.medgo.staffing.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;

public interface DoctorRepositoryDomainRepository extends DomainRepository {

    DoctorDomainAggregate save(DoctorDomainAggregate doctor);

    Optional<DoctorDomainAggregate> findById(DoctorIdDomainValueObj id);

    void deleteById(DoctorIdDomainValueObj id);

}