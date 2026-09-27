package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.query;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.shift.application.ShiftQueryService;
import com.drizzlepal.domains.medgo.shift.application.result.ShiftResult;
import com.drizzlepal.domains.medgo.staffing.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftDO;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.mapper.DoctorShiftMapper;

/** 号源排班查询实现。 */
@Component
public class ShiftQueryImpl implements ShiftQueryService {

    private final DoctorShiftMapper doctorShiftMapper;

    private final StaffingQueryPort staffingQueryPort;

    /**
     * 构造号源排班查询实现。
     *
     * @param doctorShiftMapper
     *        号源排班 Mapper
     * @param staffingQueryPort
     *        科室与医生查询端口
     */
    public ShiftQueryImpl(DoctorShiftMapper doctorShiftMapper, StaffingQueryPort staffingQueryPort) {
        this.doctorShiftMapper = doctorShiftMapper;
        this.staffingQueryPort = staffingQueryPort;
    }

    @Override
    public PageResult<ShiftResult> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size) {
        Page<DoctorShiftDO> mpPage = new Page<>(page, size);
        QueryWrapper<DoctorShiftDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (doctorId != null && !doctorId.isBlank()) {
            wrapper.eq("doctor_id", doctorId);
        }
        if (deptId != null && !deptId.isBlank()) {
            wrapper.eq("dept_id", deptId);
        }
        if (dateFrom != null) {
            wrapper.ge("shift_date", dateFrom);
        }
        if (dateTo != null) {
            wrapper.le("shift_date", dateTo);
        }
        wrapper.orderByAsc("shift_date");
        wrapper.orderByAsc("period");
        Page<DoctorShiftDO> result = doctorShiftMapper.selectPage(mpPage, wrapper);
        return new PageResult<>(toResults(result.getRecords()), result.getTotal(), page, size);
    }

    private List<ShiftResult> toResults(List<DoctorShiftDO> records) {
        Map<String, String> doctorIndex = new LinkedHashMap<>();
        Map<String, String> deptIndex = new LinkedHashMap<>();
        for (DoctorShiftDO record : records) {
            if (!doctorIndex.containsKey(record.getDoctorId())) {
                staffingQueryPort.findDoctor(record.getDoctorId())
                        .ifPresent(info -> doctorIndex.put(info.getId(), info.getName()));
            }
            if (!deptIndex.containsKey(record.getDeptId())) {
                staffingQueryPort.findDepartmentName(record.getDeptId())
                        .ifPresent(name -> deptIndex.put(record.getDeptId(), name));
            }
        }
        return records.stream().map(record -> toResult(record, doctorIndex.get(record.getDoctorId()),
                deptIndex.get(record.getDeptId()))).toList();
    }

    private ShiftResult toResult(DoctorShiftDO record, String doctorName, String deptName) {
        int total = record.getTotalQuota() == null ? 0 : record.getTotalQuota();
        int booked = record.getBookedQuota() == null ? 0 : record.getBookedQuota();
        return new ShiftResult(record.getId(), record.getDoctorId(), doctorName, record.getDeptId(), deptName,
                record.getShiftDate(), SlotPeriod.valueOf(record.getPeriod()), record.getTimeRange(), record.getFee(),
                total, booked, Math.max(total - booked, 0), record.getStatus());
    }

}