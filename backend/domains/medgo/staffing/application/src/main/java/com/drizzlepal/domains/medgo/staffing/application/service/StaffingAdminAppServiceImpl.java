package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundException;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.exception.DepartmentNameExistsAppException;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DepartmentNotFoundException;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Department;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Doctor;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentId;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorId;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 科室与医生管理服务实现。 */
public class StaffingAdminAppServiceImpl implements StaffingAdminAppService, ApplicationService {

    private final DepartmentRepository departmentRepository;

    private final DoctorRepository doctorRepository;

    private final StaffingRepository staffingQueryService;

    private final DomainLogger domainLogger;

    private final DepartmentAppAssembler departmentAssembler;

    private final DoctorAppAssembler doctorAssembler;

    public StaffingAdminAppServiceImpl(DepartmentRepository departmentRepository, DoctorRepository doctorRepository,
            StaffingRepository staffingQueryService, DepartmentAppAssembler departmentAssembler,
            DoctorAppAssembler doctorAssembler, DomainLogger domainLogger) {
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.staffingQueryService = staffingQueryService;
        this.domainLogger = domainLogger;
        this.departmentAssembler = departmentAssembler;
        this.doctorAssembler = doctorAssembler;
    }

    @Override
    public PageResult<DepartmentAppDto> listDepartments(int page, int size) {
        PageResult<Department> listDepartments = staffingQueryService.listDepartments(page, size);
        return new PageResult<>(listDepartments.getRecords().stream().map(departmentAssembler::toResult).toList(),
                listDepartments.getTotal(), listDepartments.getPage(), listDepartments.getSize());
    }

    @Override
    public DepartmentAppDto createDepartment(CreateDepartmentAppDto command) {
        ensureDepartmentNameAvailable(command.getName(), null);
        Department department = new Department(new DepartmentId(UUID.randomUUID().toString()), command.getName(),
                command.getAlias(), command.getDescription(), command.getSort());
        Department saved = departmentRepository.save(department);
        domainLogger.operation("创建科室 departmentId={} name={}", saved.getId().getValue(), saved.getName());
        return toResult(saved);
    }

    @Override
    public DepartmentAppDto updateDepartment(UpdateDepartmentAppDto command) {
        ensureDepartmentNameAvailable(command.getName(), command.getId());
        Department department = requireDepartment(command.getId());
        department.updateProfile(command.getName(), command.getAlias(), command.getDescription(), command.getSort());
        Department saved = departmentRepository.save(department);
        domainLogger.operation("更新科室 departmentId={} name={}", saved.getId().getValue(), saved.getName());
        return toResult(saved);
    }

    @Override
    public void deleteDepartment(String departmentId) {
        requireDepartment(departmentId);
        departmentRepository.deleteById(new DepartmentId(departmentId));
        domainLogger.operation("删除科室 departmentId={}", departmentId);
    }

    @Override
    public PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size) {
        PageResult<Doctor> listDoctors = staffingQueryService.listDoctors(deptId, keyword, title, page, size);
        Set<String> deptIds = listDoctors.getRecords().stream().map(Doctor::getDeptId).collect(Collectors.toSet());
        Map<String, String> deptIdNameMap = departmentRepository.listByIds(deptIds).stream()
                .collect(Collectors.toMap(i -> i.getId().getValue(), Department::getName));
        return new PageResult<>(listDoctors.getRecords().stream().map(i -> {
            return doctorAssembler.toResult(i, deptIdNameMap.get(i.getDeptId()));
        }).toList(), listDoctors.getTotal(), listDoctors.getPage(), listDoctors.getSize());
    }

    @Override
    public DoctorAppDto createDoctor(CreateDoctorAppDto command) {
        requireDeptName(command.getDeptId());
        Doctor doctor = new Doctor(new DoctorId(UUID.randomUUID().toString()), command.getDeptId(), command.getName(),
                command.getTitle(), command.getSkills(), command.getIntro(), command.getAvatar(), command.isAccepting(),
                command.getStudioId());
        Doctor saved = doctorRepository.save(doctor);
        domainLogger.operation("创建医生 doctorId={} name={}", saved.getId().getValue(), saved.getName());
        return toResult(saved);
    }

    @Override
    public DoctorAppDto updateDoctor(UpdateDoctorAppDto command) {
        Doctor doctor = requireDoctor(command.getId());
        requireDeptName(command.getDeptId());
        doctor.updateProfile(command.getName(), command.getTitle(), command.getSkills(), command.getIntro(),
                command.getAvatar(), command.getStudioId());
        doctor.setAccepting(command.isAccepting());
        Doctor saved = doctorRepository.save(doctor);
        domainLogger.operation("更新医生 doctorId={} name={}", saved.getId().getValue(), saved.getName());
        return toResult(saved);
    }

    @Override
    public void deleteDoctor(String doctorId) {
        requireDoctor(doctorId);
        doctorRepository.deleteById(new DoctorId(doctorId));
        domainLogger.operation("删除医生 doctorId={}", doctorId);
    }

    @Override
    public DoctorAppDto setDoctorAccepting(String doctorId, boolean accepting) {
        Doctor doctor = requireDoctor(doctorId);
        doctor.setAccepting(accepting);
        Doctor saved = doctorRepository.save(doctor);
        domainLogger.operation("医生接诊状态 doctorId={} accepting={}", doctorId, accepting);
        return toResult(saved);
    }

    private void ensureDepartmentNameAvailable(String name, String selfId) {
        if (departmentRepository.existsByNameAndIdNot(name, selfId)) {
            throw new DepartmentNameExistsAppException(name);
        }
    }

    private Department requireDepartment(String departmentId) {
        return departmentRepository.findById(new DepartmentId(departmentId))
                .orElseThrow(() -> new DepartmentNotFoundException(departmentId));
    }

    private Doctor requireDoctor(String doctorId) {
        return doctorRepository.findById(new DoctorId(doctorId))
                .orElseThrow(() -> new DoctorNotFoundException(doctorId));
    }

    private String requireDeptName(String deptId) {
        return departmentRepository.findById(new DepartmentId(deptId)).map(Department::getName)
                .orElseThrow(() -> new DepartmentNotFoundException(deptId));
    }

    private DepartmentAppDto toResult(Department department) {
        return new DepartmentAppDto(department.getId().getValue(), department.getName(), department.getAlias(),
                department.getDescription(), department.getSort());
    }

    private DoctorAppDto toResult(Doctor doctor) {
        String deptName = departmentRepository.findById(new DepartmentId(doctor.getDeptId())).map(Department::getName)
                .orElse(null);
        return new DoctorAppDto(doctor.getId().getValue(), doctor.getDeptId(), deptName, doctor.getName(),
                doctor.getTitle(), doctor.getTitle().label(), doctor.getSkills(), doctor.getIntro(), doctor.getAvatar(),
                doctor.getRating(), doctor.getBrowseCount(), doctor.isAccepting(), doctor.getStudioId());
    }

}