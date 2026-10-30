package com.drizzlepal.domains.medgo.staffing.application.assembler;

import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.common.application.assembler.ApplicationAssembler;

public class DoctorAppAssembler implements ApplicationAssembler {

    public DoctorAppDto toResult(DoctorDomainAggregate doctor, String deptName) {
        return new DoctorAppDto(doctor.getId().getValue(), doctor.getDeptId(), deptName, doctor.getName(),
                doctor.getTitle(), doctor.getTitle().label(), doctor.getSkills(), doctor.getIntro(), doctor.getAvatar(),
                doctor.getRating(), doctor.getBrowseCount(), doctor.isAccepting(), doctor.getStudioId());
    }

}
