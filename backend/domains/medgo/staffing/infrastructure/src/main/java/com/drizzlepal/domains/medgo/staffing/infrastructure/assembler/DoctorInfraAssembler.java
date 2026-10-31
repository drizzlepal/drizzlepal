package com.drizzlepal.domains.medgo.staffing.infrastructure.assembler;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorInfraDataObj;

/** 医生装配器。 */
@Component
public class DoctorInfraAssembler implements InfrastructureAssembler {

    /** 擅长技能存储分隔符。 */
    private static final String SKILL_SEPARATOR = ",";

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        医生数据对象
     * @return 医生领域聚合，入参为空时返回 null
     */
    public DoctorDomainAggregate toDomain(DoctorInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(new DoctorIdDomainValueObj(dataObject.getId()),
                dataObject.getDeptId(), dataObject.getName(), parseTitle(dataObject.getTitle()),
                splitSkills(dataObject.getSkills()), dataObject.getIntro(), dataObject.getAvatar(),
                Boolean.TRUE.equals(dataObject.getAccepting()), dataObject.getStudioId());
        if (dataObject.getRating() != null) {
            doctor.updateRating(dataObject.getRating());
        }
        doctor.restoreBrowseCount(dataObject.getBrowseCount() == null ? 0 : dataObject.getBrowseCount());
        doctor.setCreatedBy(dataObject.getCreatedBy());
        doctor.setUpdatedBy(dataObject.getUpdatedBy());
        doctor.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        doctor.setDeletedBy(dataObject.getDeletedBy());
        doctor.setCreatedAt(dataObject.getCreatedAt());
        doctor.setUpdatedAt(dataObject.getUpdatedAt());
        doctor.setDeletedAt(dataObject.getDeletedAt());
        return doctor;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param doctor
     *        医生领域聚合
     * @return 医生数据对象
     */
    public DoctorInfraDataObj toDataObject(DoctorDomainAggregate doctor) {
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId(doctor.getId().getValue());
        dataObject.setDeptId(doctor.getDeptId());
        dataObject.setName(doctor.getName());
        dataObject.setTitle(doctor.getTitle().name());
        dataObject.setSkills(String.join(SKILL_SEPARATOR, doctor.getSkills()));
        dataObject.setIntro(doctor.getIntro());
        dataObject.setAvatar(doctor.getAvatar());
        dataObject.setRating(doctor.getRating());
        dataObject.setBrowseCount(doctor.getBrowseCount());
        dataObject.setAccepting(doctor.isAccepting());
        dataObject.setStudioId(doctor.getStudioId());
        return dataObject;
    }

    /**
     * 领域聚合转查询结果。
     *
     * @param doctor
     *        医生领域聚合
     * @param deptName
     *        科室名称
     * @return 医生查询结果
     */
    public DoctorAppDto toResult(DoctorDomainAggregate doctor, String deptName) {
        return new DoctorAppDto(doctor.getId().getValue(), doctor.getDeptId(), deptName, doctor.getName(),
                doctor.getTitle(), doctor.getTitle().label(), doctor.getSkills(), doctor.getIntro(), doctor.getAvatar(),
                doctor.getRating(), doctor.getBrowseCount(), doctor.isAccepting(), doctor.getStudioId());
    }

    /**
     * 数据对象转查询结果。
     *
     * @param dataObject
     *        医生数据对象
     * @param deptName
     *        科室名称
     * @return 医生查询结果
     */
    public DoctorAppDto toResult(DoctorInfraDataObj dataObject, String deptName) {
        return new DoctorAppDto(dataObject.getId(), dataObject.getDeptId(), deptName, dataObject.getName(),
                parseTitle(dataObject.getTitle()), parseTitle(dataObject.getTitle()).label(),
                splitSkills(dataObject.getSkills()), dataObject.getIntro(), dataObject.getAvatar(),
                dataObject.getRating() == null ? BigDecimal.ZERO : dataObject.getRating(),
                dataObject.getBrowseCount() == null ? 0 : dataObject.getBrowseCount(),
                Boolean.TRUE.equals(dataObject.getAccepting()), dataObject.getStudioId());
    }

    private DoctorTitleDomainEnum parseTitle(String value) {
        if (value == null || value.isBlank()) {
            return DoctorTitleDomainEnum.ATTENDING;
        }
        try {
            return DoctorTitleDomainEnum.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return DoctorTitleDomainEnum.ATTENDING;
        }
    }

    private List<String> splitSkills(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(SKILL_SEPARATOR)).map(String::trim).filter(s -> !s.isBlank())
                .filter(Objects::nonNull).toList();
    }

}