package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DepartmentAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.assembler.DoctorAppAssembler;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.exception.DepartmentNameExistsAppException;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DepartmentNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DepartmentRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.DoctorRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 科室与医生管理服务实现。 */
public class StaffingAdminAppServiceImpl implements StaffingAdminAppService, ApplicationService {

    /**
     * 科室仓储
     */
    private final DepartmentRepositoryDomainRepository departmentRepository;

    /**
     * 医生仓储
     */
    private final DoctorRepositoryDomainRepository doctorRepository;

    /**
     * 挂号查询服务
     */
    private final StaffingRepositoryDomainRepository staffingQueryService;

    /**
     * 领域日志器
     */
    private final DomainLogger domainLogger;

    /**
     * 科室 DTO 装配器
     */
    private final DepartmentAppAssembler departmentAssembler;

    /**
     * 医生 DTO 装配器
     */
    private final DoctorAppAssembler doctorAssembler;

    /**
     * 构造科室与医生管理服务实现。
     *
     * @param departmentRepository 科室仓储
     * @param doctorRepository       医生仓储
     * @param staffingQueryService   挂号查询服务
     * @param departmentAssembler    科室 DTO 装配器
     * @param doctorAssembler        医生 DTO 装配器
     * @param domainLogger           领域日志器
     */
    public StaffingAdminAppServiceImpl(DepartmentRepositoryDomainRepository departmentRepository,
            DoctorRepositoryDomainRepository doctorRepository, StaffingRepositoryDomainRepository staffingQueryService,
            DepartmentAppAssembler departmentAssembler, DoctorAppAssembler doctorAssembler, DomainLogger domainLogger) {
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.staffingQueryService = staffingQueryService;
        this.domainLogger = domainLogger;
        this.departmentAssembler = departmentAssembler;
        this.doctorAssembler = doctorAssembler;
    }

    @Override
    public PageResult<DepartmentAppDto> listDepartments(int page, int size) {
        PageResult<DepartmentDomainAggregate> listDepartments = staffingQueryService.listDepartments(page, size);
        return new PageResult<>(listDepartments.getRecords().stream().map(departmentAssembler::toResult).toList(),
                listDepartments.getTotal(), listDepartments.getPage(), listDepartments.getSize());
    }

    @Override
    public DepartmentAppDto createDepartment(CreateDepartmentAppDto command) {
        long start = System.currentTimeMillis();
        ensureDepartmentNameAvailable(command.getName(), null);
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj(UUID.randomUUID().toString()), command.getName(), command.getAlias(),
                command.getDescription(), command.getSort());
        DepartmentDomainAggregate saved = departmentRepository.save(department);
        domainLogger.trace(System.currentTimeMillis() - start, "创建科室",
                Map.of("departmentId", saved.getId().getValue(), "name", saved.getName()));
        return toResult(saved);
    }

    @Override
    public DepartmentAppDto updateDepartment(UpdateDepartmentAppDto command) {
        long start = System.currentTimeMillis();
        ensureDepartmentNameAvailable(command.getName(), command.getId());
        DepartmentDomainAggregate department = requireDepartment(command.getId());
        department.updateProfile(command.getName(), command.getAlias(), command.getDescription(), command.getSort());
        DepartmentDomainAggregate saved = departmentRepository.save(department);
        domainLogger.trace(System.currentTimeMillis() - start, "更新科室",
                Map.of("departmentId", saved.getId().getValue(), "name", saved.getName()));
        return toResult(saved);
    }

    @Override
    public void deleteDepartment(String departmentId) {
        long start = System.currentTimeMillis();
        requireDepartment(departmentId);
        departmentRepository.deleteById(new DepartmentIdDomainValueObj(departmentId));
        domainLogger.trace(System.currentTimeMillis() - start, "删除科室", Map.of("departmentId", departmentId));
    }

    @Override
    public PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitleDomainEnum title, int page,
            int size) {
        PageResult<DoctorDomainAggregate> listDoctors = staffingQueryService.listDoctors(deptId, keyword, title, page,
                size);
        Set<String> deptIds = listDoctors.getRecords().stream().map(DoctorDomainAggregate::getDeptId)
                .collect(Collectors.toSet());
        Map<String, String> deptIdNameMap = departmentRepository.listByIds(deptIds).stream()
                .collect(Collectors.toMap(i -> i.getId().getValue(), DepartmentDomainAggregate::getName));
        return new PageResult<>(listDoctors.getRecords().stream().map(i -> {
            return doctorAssembler.toResult(i, deptIdNameMap.get(i.getDeptId()));
        }).toList(), listDoctors.getTotal(), listDoctors.getPage(), listDoctors.getSize());
    }

    @Override
    public DoctorAppDto createDoctor(CreateDoctorAppDto command) {
        long start = System.currentTimeMillis();
        requireDeptName(command.getDeptId());
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj(UUID.randomUUID().toString()), command.getDeptId(), command.getName(),
                command.getTitle(), command.getSkills(), command.getIntro(), command.getAvatar(), command.isAccepting(),
                command.getStudioId());
        DoctorDomainAggregate saved = doctorRepository.save(doctor);
        domainLogger.trace(System.currentTimeMillis() - start, "创建医生",
                Map.of("doctorId", saved.getId().getValue(), "name", saved.getName()));
        return toResult(saved);
    }

    @Override
    public DoctorAppDto updateDoctor(UpdateDoctorAppDto command) {
        long start = System.currentTimeMillis();
        DoctorDomainAggregate doctor = requireDoctor(command.getId());
        requireDeptName(command.getDeptId());
        doctor.updateProfile(command.getName(), command.getTitle(), command.getSkills(), command.getIntro(),
                command.getAvatar(), command.getStudioId());
        doctor.setAccepting(command.isAccepting());
        DoctorDomainAggregate saved = doctorRepository.save(doctor);
        domainLogger.trace(System.currentTimeMillis() - start, "更新医生",
                Map.of("doctorId", saved.getId().getValue(), "name", saved.getName()));
        return toResult(saved);
    }

    @Override
    public void deleteDoctor(String doctorId) {
        long start = System.currentTimeMillis();
        requireDoctor(doctorId);
        doctorRepository.deleteById(new DoctorIdDomainValueObj(doctorId));
        domainLogger.trace(System.currentTimeMillis() - start, "删除医生", Map.of("doctorId", doctorId));
    }

    @Override
    public DoctorAppDto setDoctorAccepting(String doctorId, boolean accepting) {
        long start = System.currentTimeMillis();
        DoctorDomainAggregate doctor = requireDoctor(doctorId);
        doctor.setAccepting(accepting);
        DoctorDomainAggregate saved = doctorRepository.save(doctor);
        domainLogger.trace(System.currentTimeMillis() - start, "医生接诊状态",
                Map.of("doctorId", doctorId, "accepting", accepting));
        return toResult(saved);
    }

    private void ensureDepartmentNameAvailable(String name, String selfId) {
        if (departmentRepository.existsByNameAndIdNot(name, selfId)) {
            throw new DepartmentNameExistsAppException(name);
        }
    }

    private DepartmentDomainAggregate requireDepartment(String departmentId) {
        return departmentRepository.findById(new DepartmentIdDomainValueObj(departmentId))
                .orElseThrow(() -> new DepartmentNotFoundExceptionDomainException(departmentId));
    }

    private DoctorDomainAggregate requireDoctor(String doctorId) {
        return doctorRepository.findById(new DoctorIdDomainValueObj(doctorId))
                .orElseThrow(() -> new DoctorNotFoundDomainException(doctorId));
    }

    private String requireDeptName(String deptId) {
        return departmentRepository.findById(new DepartmentIdDomainValueObj(deptId))
                .map(DepartmentDomainAggregate::getName)
                .orElseThrow(() -> new DepartmentNotFoundExceptionDomainException(deptId));
    }

    private DepartmentAppDto toResult(DepartmentDomainAggregate department) {
        return new DepartmentAppDto(department.getId().getValue(), department.getName(), department.getAlias(),
                department.getDescription(), department.getSort());
    }

    private DoctorAppDto toResult(DoctorDomainAggregate doctor) {
        String deptName = departmentRepository.findById(new DepartmentIdDomainValueObj(doctor.getDeptId()))
                .map(DepartmentDomainAggregate::getName).orElseGet(() -> null);
        return new DoctorAppDto(doctor.getId().getValue(), doctor.getDeptId(), deptName, doctor.getName(),
                doctor.getTitle(), doctor.getTitle().label(), doctor.getSkills(), doctor.getIntro(), doctor.getAvatar(),
                doctor.getRating(), doctor.getBrowseCount(), doctor.isAccepting(), doctor.getStudioId());
    }

}