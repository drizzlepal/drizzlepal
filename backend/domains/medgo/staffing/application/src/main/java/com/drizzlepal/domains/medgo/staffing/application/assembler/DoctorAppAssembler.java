package com.drizzlepal.domains.medgo.staffing.application.assembler;

import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.common.application.assembler.ApplicationAssembler;

/** 医生 DTO 装配器。 */
public class DoctorAppAssembler implements ApplicationAssembler {

    /**
     * 将医生聚合根装配为医生 DTO。
     *
     * @param doctor  医生聚合根
     * @param deptName 所属科室名称
     * @return 医生 DTO
     */
    public DoctorAppDto toResult(DoctorDomainAggregate doctor, String deptName) {
        return new DoctorAppDto(doctor.getId().getValue(), doctor.getDeptId(), deptName, doctor.getName(),
                doctor.getTitle(), doctor.getTitle().label(), doctor.getSkills(), doctor.getIntro(), doctor.getAvatar(),
                doctor.getRating(), doctor.getBrowseCount(), doctor.isAccepting(), doctor.getStudioId());
    }

}
