package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.query;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfo;
import com.drizzlepal.domains.medgo.staffing.application.StaffingQueryService;
import com.drizzlepal.domains.medgo.staffing.application.result.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.application.result.DoctorResult;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DoctorNotFoundException;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;
import com.drizzlepal.domains.medgo.staffing.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.assembler.DepartmentAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.assembler.DoctorAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DepartmentDO;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorDO;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DepartmentMapper;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DoctorMapper;

/**
 * 科室与医生查询实现：承载小程序端查询服务与跨子域查询端口。
 */
@Component
public class StaffingQueryImpl implements StaffingQueryService, StaffingQueryPort {

    private final DepartmentMapper departmentMapper;

    private final DoctorMapper doctorMapper;

    private final DepartmentAssembler departmentAssembler;

    private final DoctorAssembler doctorAssembler;

    /**
     * 构造科室与医生查询实现。
     *
     * @param departmentMapper
     *        科室 Mapper
     * @param doctorMapper
     *        医生 Mapper
     * @param departmentAssembler
     *        科室装配器
     * @param doctorAssembler
     *        医生装配器
     */
    public StaffingQueryImpl(DepartmentMapper departmentMapper, DoctorMapper doctorMapper,
            DepartmentAssembler departmentAssembler, DoctorAssembler doctorAssembler) {
        this.departmentMapper = departmentMapper;
        this.doctorMapper = doctorMapper;
        this.departmentAssembler = departmentAssembler;
        this.doctorAssembler = doctorAssembler;
    }

    @Override
    public PageResult<DepartmentResult> listDepartments(int page, int size) {
        Page<DepartmentDO> mpPage = new Page<>(page, size);
        QueryWrapper<DepartmentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        wrapper.orderByAsc("created_at");
        Page<DepartmentDO> result = departmentMapper.selectPage(mpPage, wrapper);
        List<DepartmentResult> records = result.getRecords().stream()
                .map(departmentAssembler::toResult).toList();
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    @Override
    public PageResult<DoctorResult> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size) {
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
        return new PageResult<>(toResults(result.getRecords()), result.getTotal(), page, size);
    }

    @Override
    public DoctorResult getDoctor(String doctorId) {
        DoctorDO dataObject = findActiveDoctor(doctorId);
        if (dataObject == null) {
            throw new DoctorNotFoundException(doctorId);
        }
        return doctorAssembler.toResult(dataObject, departmentName(dataObject.getDeptId()).orElse(null));
    }

    @Override
    public Optional<StaffingDoctorInfo> findDoctor(String doctorId) {
        DoctorDO dataObject = findActiveDoctor(doctorId);
        if (dataObject == null) {
            return Optional.empty();
        }
        String deptName = departmentName(dataObject.getDeptId()).orElse(null);
        String titleLabel = titleLabel(dataObject.getTitle());
        return Optional.of(new StaffingDoctorInfo(dataObject.getId(), dataObject.getDeptId(), deptName,
                dataObject.getName(), titleLabel, dataObject.getIntro(),
                Boolean.TRUE.equals(dataObject.getAccepting())));
    }

    @Override
    public Optional<String> findDepartmentName(String deptId) {
        return departmentName(deptId);
    }

    private List<DoctorResult> toResults(List<DoctorDO> records) {
        List<String> deptIds = records.stream().map(DoctorDO::getDeptId).filter(Objects::nonNull).distinct().toList();
        Map<String, String> deptIndex = deptIndex(deptIds);
        return records.stream().map(dataObject -> doctorAssembler.toResult(dataObject,
                deptIndex.get(dataObject.getDeptId()))).toList();
    }

    private Map<String, String> deptIndex(List<String> deptIds) {
        if (deptIds.isEmpty()) {
            return Map.of();
        }
        return departmentMapper.selectBatchIds(deptIds).stream().collect(Collectors.toMap(DepartmentDO::getId,
                DepartmentDO::getName, (left, right) -> left));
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

    private String titleLabel(String title) {
        if (title == null || title.isBlank()) {
            return null;
        }
        try {
            return com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle.valueOf(title).label();
        } catch (IllegalArgumentException ex) {
            return title;
        }
    }

}