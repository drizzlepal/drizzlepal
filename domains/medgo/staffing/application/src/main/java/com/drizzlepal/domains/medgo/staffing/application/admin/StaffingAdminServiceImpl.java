package com.drizzlepal.domains.medgo.staffing.application.admin;

import java.util.UUID;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.StaffingQueryService;
import com.drizzlepal.domains.medgo.staffing.application.command.CreateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.command.CreateDoctorCommand;
import com.drizzlepal.domains.medgo.staffing.application.command.UpdateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.command.UpdateDoctorCommand;
import com.drizzlepal.domains.medgo.staffing.application.exception.DepartmentNameExistsException;
import com.drizzlepal.domains.medgo.staffing.application.result.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.application.result.DoctorResult;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DepartmentNotFoundException;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DoctorNotFoundException;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Department;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Doctor;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentId;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorId;
import com.drizzlepal.domains.medgo.staffing.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepository;

/** 科室与医生管理服务实现。 */
public class StaffingAdminServiceImpl extends AbstractApplicationService implements StaffingAdminService {

    private final DepartmentRepository departmentRepository;

    private final DoctorRepository doctorRepository;

    private final StaffingQueryService staffingQueryService;

    private final StaffingQueryPort staffingQueryPort;

    private final DomainLogger domainLogger;

    /**
     * 构造科室与医生管理服务实现。
     *
     * @param departmentRepository
     *        科室仓储
     * @param doctorRepository
     *        医生仓储
     * @param staffingQueryService
     *        科室与医生查询服务
     * @param staffingQueryPort
     *        科室与医生查询端口
     * @param domainLogger
     *        领域日志
     */
    public StaffingAdminServiceImpl(DepartmentRepository departmentRepository, DoctorRepository doctorRepository,
            StaffingQueryService staffingQueryService, StaffingQueryPort staffingQueryPort, DomainLogger domainLogger) {
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.staffingQueryService = staffingQueryService;
        this.staffingQueryPort = staffingQueryPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public PageResult<DepartmentResult> listDepartments(int page, int size) {
        return staffingQueryService.listDepartments(page, size);
    }

    @Override
    public DepartmentResult createDepartment(CreateDepartmentCommand command) {
        ensureDepartmentNameAvailable(command.getName(), null);
        Department department = new Department(new DepartmentId(UUID.randomUUID().toString()), command.getName(),
                command.getAlias(), command.getDescription(), command.getSort());
        Department saved = departmentRepository.save(department);
        domainLogger.operation("创建科室 departmentId={} name={}", saved.getId().getValue(), saved.getName());
        return toResult(saved);
    }

    @Override
    public DepartmentResult updateDepartment(UpdateDepartmentCommand command) {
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
    public PageResult<DoctorResult> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size) {
        return staffingQueryService.listDoctors(deptId, keyword, title, page, size);
    }

    @Override
    public DoctorResult createDoctor(CreateDoctorCommand command) {
        requireDeptName(command.getDeptId());
        Doctor doctor = new Doctor(new DoctorId(UUID.randomUUID().toString()), command.getDeptId(), command.getName(),
                command.getTitle(), command.getSkills(), command.getIntro(), command.getAvatar(), command.isAccepting(),
                command.getStudioId());
        Doctor saved = doctorRepository.save(doctor);
        domainLogger.operation("创建医生 doctorId={} name={}", saved.getId().getValue(), saved.getName());
        return toResult(saved);
    }

    @Override
    public DoctorResult updateDoctor(UpdateDoctorCommand command) {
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
    public DoctorResult setDoctorAccepting(String doctorId, boolean accepting) {
        Doctor doctor = requireDoctor(doctorId);
        doctor.setAccepting(accepting);
        Doctor saved = doctorRepository.save(doctor);
        domainLogger.operation("医生接诊状态 doctorId={} accepting={}", doctorId, accepting);
        return toResult(saved);
    }

    private void ensureDepartmentNameAvailable(String name, String selfId) {
        if (departmentRepository.existsByNameAndIdNot(name, selfId)) {
            throw new DepartmentNameExistsException(name);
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
        return staffingQueryPort.findDepartmentName(deptId)
                .orElseThrow(() -> new DepartmentNotFoundException(deptId));
    }

    private DepartmentResult toResult(Department department) {
        return new DepartmentResult(department.getId().getValue(), department.getName(), department.getAlias(),
                department.getDescription(), department.getSort());
    }

    private DoctorResult toResult(Doctor doctor) {
        String deptName = staffingQueryPort.findDepartmentName(doctor.getDeptId()).orElse(null);
        return new DoctorResult(doctor.getId().getValue(), doctor.getDeptId(), deptName, doctor.getName(),
                doctor.getTitle(), doctor.getTitle().label(), doctor.getSkills(), doctor.getIntro(),
                doctor.getAvatar(), doctor.getRating(), doctor.getBrowseCount(), doctor.isAccepting(),
                doctor.getStudioId());
    }

}