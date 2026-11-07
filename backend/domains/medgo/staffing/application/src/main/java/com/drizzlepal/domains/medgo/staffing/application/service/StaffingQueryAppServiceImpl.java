package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 挂号查询服务实现。 */
public class StaffingQueryAppServiceImpl implements StaffingQueryAppService, ApplicationService {

    /**
     * 挂号仓储
     */
    private final StaffingRepositoryDomainRepository staffingRepository;

    /**
     * 科室仓储
     */
    private final DepartmentRepositoryDomainRepository departmentRepository;

    /**
     * 科室 DTO 装配器
     */
    private final DepartmentAppAssembler departmentAssember;

    /**
     * 医生 DTO 装配器
     */
    private final DoctorAppAssembler doctorAssember;

    /**
     * 构造挂号查询服务实现。
     *
     * @param staffingRepository    挂号仓储
     * @param departmentAssember    科室 DTO 装配器
     * @param doctorAssember        医生 DTO 装配器
     * @param departmentRepository  科室仓储
     */
    public StaffingQueryAppServiceImpl(StaffingRepositoryDomainRepository staffingRepository,
            DepartmentAppAssembler departmentAssember, DoctorAppAssembler doctorAssember,
            DepartmentRepositoryDomainRepository departmentRepository) {
        this.staffingRepository = staffingRepository;
        this.departmentAssember = departmentAssember;
        this.doctorAssember = doctorAssember;
        this.departmentRepository = departmentRepository;
    }

    @Override
    public PageResult<DepartmentAppDto> listDepartments(int page, int size) {
        PageResult<DepartmentDomainAggregate> listDepartments = staffingRepository.listDepartments(page, size);
        return new PageResult<>(listDepartments.getRecords().stream().map(departmentAssember::toResult).toList(),
                listDepartments.getTotal(), listDepartments.getPage(), listDepartments.getSize());
    }

    @Override
    public PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitleDomainEnum title, int page,
            int size) {
        PageResult<DoctorDomainAggregate> listDoctors = staffingRepository.listDoctors(deptId, keyword, title, page,
                size);
        Map<String, String> deptIdNameMap = departmentRepository
                .listByIds(listDoctors.getRecords().stream().map(DoctorDomainAggregate::getDeptId)
                        .collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(i -> i.getId().getValue(), i -> i.getName()));
        return new PageResult<>(listDoctors.getRecords().stream().map(i -> {
            return doctorAssember.toResult(i, deptIdNameMap.get(i.getDeptId()));
        }).toList(), listDoctors.getTotal(), listDoctors.getPage(), listDoctors.getSize());
    }

    @Override
    public DoctorAppDto getDoctor(String id) {
        DoctorDomainAggregate doctor = staffingRepository.getDoctor(id);
        return doctorAssember.toResult(staffingRepository.getDoctor(id),
                staffingRepository.getDepartmentName(doctor.getDeptId()).orElseGet(() -> null));
    }

    @Override
    public Optional<String> getDepartmentName(String deptId) {
        return staffingRepository.getDepartmentName(deptId);
    }

}
