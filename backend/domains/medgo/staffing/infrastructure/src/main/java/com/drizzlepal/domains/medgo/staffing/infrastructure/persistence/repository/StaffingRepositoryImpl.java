package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DepartmentAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DoctorAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DepartmentDO;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorDO;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DepartmentMapper;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DoctorMapper;

/**
 * 科室与医生查询实现。
 */
@Component
public class StaffingRepositoryImpl implements StaffingRepositoryDomainRepository {

    private final DepartmentMapper departmentMapper;

    private final DoctorMapper doctorMapper;

    private final DepartmentAssembler departmentAssembler;

    private final DoctorAssembler doctorAssembler;

    /**
     * 构造科室与医生查询实现。
     *
     * @param departmentMapper    科室 Mapper
     * @param doctorMapper        医生 Mapper
     * @param departmentAssembler 科室装配器
     * @param doctorAssembler     医生装配器
     */
    public StaffingRepositoryImpl(DepartmentMapper departmentMapper, DoctorMapper doctorMapper,
            DepartmentAssembler departmentAssembler, DoctorAssembler doctorAssembler) {
        this.departmentMapper = departmentMapper;
        this.doctorMapper = doctorMapper;
        this.departmentAssembler = departmentAssembler;
        this.doctorAssembler = doctorAssembler;
    }

    @Override
    public PageResult<DepartmentDomainAggregate> listDepartments(int page, int size) {
        Page<DepartmentDO> mpPage = new Page<>(page, size);
        QueryWrapper<DepartmentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        wrapper.orderByAsc("created_at");
        Page<DepartmentDO> result = departmentMapper.selectPage(mpPage, wrapper);
        List<DepartmentDomainAggregate> records = result.getRecords().stream().map(departmentAssembler::toDomain).toList();
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    @Override
    public PageResult<DoctorDomainAggregate> listDoctors(String deptId, String keyword, DoctorTitleDomainEnum title, int page, int size) {
        Page<DoctorDO> mpPage = new Page<>(page, size);
        QueryWrapper<DoctorDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (deptId != null && !deptId.isBlank()) {
            wrapper.eq("dept_id", deptId);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(inner -> inner.like("name", keyword).or().like("title", keyword));
        }
        if (title != null) {
            wrapper.eq("title", title.name());
        }
        wrapper.orderByDesc("created_at");
        Page<DoctorDO> result = doctorMapper.selectPage(mpPage, wrapper);
        return new PageResult<>(toDomains(result.getRecords()), result.getTotal(), page, size);
    }

    @Override
    public DoctorDomainAggregate getDoctor(String doctorId) {
        DoctorDO dataObject = findActiveDoctor(doctorId);
        if (dataObject == null) {
            throw new DoctorNotFoundDomainException(doctorId);
        }
        return doctorAssembler.toDomain(dataObject);
    }

    @Override
    public Optional<String> getDepartmentName(String deptId) {
        return departmentName(deptId);
    }

    private List<DoctorDomainAggregate> toDomains(List<DoctorDO> records) {
        return records.stream().map(dataObject -> doctorAssembler.toDomain(dataObject)).toList();
    }

    private DoctorDO findActiveDoctor(String doctorId) {
        QueryWrapper<DoctorDO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", doctorId);
        wrapper.eq("deleted", Boolean.FALSE);
        return doctorMapper.selectOne(wrapper);
    }

    private Optional<String> departmentName(String deptId) {
        if (deptId == null || deptId.isBlank()) {
            return Optional.empty();
        }
        QueryWrapper<DepartmentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", deptId);
        wrapper.eq("deleted", Boolean.FALSE);
        DepartmentDO dataObject = departmentMapper.selectOne(wrapper);
        return dataObject == null ? Optional.empty() : Optional.ofNullable(dataObject.getName());
    }

}