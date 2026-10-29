package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Department;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Doctor;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class StaffingQueryAppServiceImpl implements StaffingQueryAppService, ApplicationService {

    private final StaffingRepository staffingRepository;

    private final DepartmentRepository departmentRepository;

    private final DepartmentAppAssembler departmentAssember;

    private final DoctorAppAssembler doctorAssember;

    public StaffingQueryAppServiceImpl(StaffingRepository staffingRepository, DepartmentAppAssembler departmentAssember,
            DoctorAppAssembler doctorAssember, DepartmentRepository departmentRepository) {
        this.staffingRepository = staffingRepository;
        this.departmentAssember = departmentAssember;
        this.doctorAssember = doctorAssember;
        this.departmentRepository = departmentRepository;
    }

    @Override
    public PageResult<DepartmentAppDto> listDepartments(int page, int size) {
        PageResult<Department> listDepartments = staffingRepository.listDepartments(page, size);
        return new PageResult<>(listDepartments.getRecords().stream().map(departmentAssember::toResult).toList(),
                listDepartments.getTotal(), listDepartments.getPage(), listDepartments.getSize());
    }

    @Override
    public PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size) {
        PageResult<Doctor> listDoctors = staffingRepository.listDoctors(deptId, keyword, title, page, size);
        Map<String, String> deptIdNameMap = departmentRepository
                .listByIds(listDoctors.getRecords().stream().map(Doctor::getDeptId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(i -> i.getId().getValue(), i -> i.getName()));
        return new PageResult<>(listDoctors.getRecords().stream().map(i -> {
            return doctorAssember.toResult(i, deptIdNameMap.get(i.getDeptId()));
        }).toList(), listDoctors.getTotal(), listDoctors.getPage(), listDoctors.getSize());
    }

    @Override
    public DoctorAppDto getDoctor(String id) {
        Doctor doctor = staffingRepository.getDoctor(id);
        return doctorAssember.toResult(staffingRepository.getDoctor(id),
                staffingRepository.getDepartmentName(doctor.getDeptId()).orElse(null));
    }

    @Override
    public Optional<String> getDepartmentName(String deptId) {
        return staffingRepository.getDepartmentName(deptId);
    }

}
