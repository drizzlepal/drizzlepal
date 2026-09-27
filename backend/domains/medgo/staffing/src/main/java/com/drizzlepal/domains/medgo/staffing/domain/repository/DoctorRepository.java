package com.drizzlepal.domains.medgo.staffing.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Doctor;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorId;

public interface DoctorRepository extends DomainRepository<Doctor, DoctorId> {

    Doctor save(Doctor doctor);

    Optional<Doctor> findById(DoctorId id);

    void deleteById(DoctorId id);

}