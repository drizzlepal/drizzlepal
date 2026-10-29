package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAssember;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAssember;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorResult;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Department;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Doctor;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepository;

public class StaffingQueryServiceImpl implements StaffingQueryService {

    private final StaffingRepository staffingRepository;

    private final DepartmentRepository departmentRepository;

    private final DepartmentAssember departmentAssember;

    private final DoctorAssember doctorAssember;

    public StaffingQueryServiceImpl(StaffingRepository staffingRepository, DepartmentAssember departmentAssember,
            DoctorAssember doctorAssember, DepartmentRepository departmentRepository) {
        this.staffingRepository = staffingRepository;
        this.departmentAssember = departmentAssember;
        this.doctorAssember = doctorAssember;
        this.departmentRepository = departmentRepository;
    }

    @Override
    public PageResult<DepartmentResult> listDepartments(int page, int size) {
        PageResult<Department> listDepartments = staffingRepository.listDepartments(page, size);
        return new PageResult<>(listDepartments.getRecords().stream().map(departmentAssember::toResult).toList(),
                listDepartments.getTotal(), listDepartments.getPage(), listDepartments.getSize());
    }

    @Override
    public PageResult<DoctorResult> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size) {
        PageResult<Doctor> listDoctors = staffingRepository.listDoctors(deptId, keyword, title, page, size);
        Map<String, String> deptIdNameMap = departmentRepository
                .listByIds(listDoctors.getRecords().stream().map(Doctor::getDeptId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(i -> i.getId().getValue(), i -> i.getName()));
        return new PageResult<>(listDoctors.getRecords().stream().map(i -> {
            return doctorAssember.toResult(i, deptIdNameMap.get(i.getDeptId()));
        }).toList(), listDoctors.getTotal(), listDoctors.getPage(), listDoctors.getSize());
    }

    @Override
    public DoctorResult getDoctor(String id) {
        Doctor doctor = staffingRepository.getDoctor(id);
        return doctorAssember.toResult(staffingRepository.getDoctor(id),
                staffingRepository.getDepartmentName(doctor.getDeptId()).orElse(null));
    }

    @Override
    public Optional<String> getDepartmentName(String deptId) {
        return staffingRepository.getDepartmentName(deptId);
    }

}
