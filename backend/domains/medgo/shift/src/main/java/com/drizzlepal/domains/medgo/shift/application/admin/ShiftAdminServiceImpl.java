package com.drizzlepal.domains.medgo.shift.application.admin;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.shift.application.ShiftQueryService;
import com.drizzlepal.domains.medgo.shift.application.command.GenerateShiftCommand;
import com.drizzlepal.domains.medgo.shift.application.command.UpdateShiftCommand;
import com.drizzlepal.domains.medgo.shift.application.result.ShiftResult;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundException;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DoctorNotFoundException;
import com.drizzlepal.domains.medgo.staffing.domain.port.StaffingQueryPort;

/** 号源排班管理服务实现。 */
public class ShiftAdminServiceImpl extends AbstractApplicationService implements ShiftAdminService {

    private final DoctorShiftRepository doctorShiftRepository;

    private final ShiftQueryService shiftQueryService;

    private final StaffingQueryPort staffingQueryPort;

    private final DomainLogger domainLogger;

    /**
     * 构造号源排班管理服务实现。
     *
     * @param doctorShiftRepository
     *        号源排班仓储
     * @param shiftQueryService
     *        号源排班查询服务
     * @param staffingQueryPort
     *        科室与医生查询端口
     * @param domainLogger
     *        领域日志
     */
    public ShiftAdminServiceImpl(DoctorShiftRepository doctorShiftRepository, ShiftQueryService shiftQueryService,
            StaffingQueryPort staffingQueryPort, DomainLogger domainLogger) {
        this.doctorShiftRepository = doctorShiftRepository;
        this.shiftQueryService = shiftQueryService;
        this.staffingQueryPort = staffingQueryPort;
        this.domainLogger = domainLogger;
    }

    @Override
    @Transactional
    public int generate(GenerateShiftCommand command) {
        String deptId = staffingQueryPort.findDoctor(command.getDoctorId())
                .orElseThrow(() -> new DoctorNotFoundException(command.getDoctorId())).getDeptId();
        int created = 0;
        for (int day = 0; day < command.getDays(); day++) {
            LocalDate date = command.getStartDate().plusDays(day);
            for (var period : command.getPeriods()) {
                if (doctorShiftRepository.existsByDoctorIdAndDateAndPeriod(command.getDoctorId(), date, period)) {
                    continue;
                }
                DoctorShift shift = new DoctorShift(new DoctorShiftId(UUID.randomUUID().toString()),
                        command.getDoctorId(), deptId, date, period, command.getTimeRange(), command.getFee(),
                        command.getTotalQuota());
                doctorShiftRepository.save(shift);
                created++;
            }
        }
        domainLogger.operation("生成排班 doctorId={} startDate={} days={} created={}", command.getDoctorId(),
                command.getStartDate(), command.getDays(), created);
        return created;
    }

    @Override
    public PageResult<ShiftResult> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size) {
        return shiftQueryService.page(doctorId, deptId, dateFrom, dateTo, page, size);
    }

    @Override
    public ShiftResult update(UpdateShiftCommand command) {
        DoctorShift shift = requireShift(command.getId());
        shift.updateInfo(command.getTimeRange(), command.getFee(), command.getTotalQuota());
        DoctorShift saved = doctorShiftRepository.save(shift);
        domainLogger.operation("更新排班 shiftId={} totalQuota={}", saved.getId().getValue(), saved.getTotalQuota());
        return toResult(saved);
    }

    @Override
    public ShiftResult close(String shiftId) {
        DoctorShift shift = requireShift(shiftId);
        shift.close();
        DoctorShift saved = doctorShiftRepository.save(shift);
        domainLogger.operation("停诊排班 shiftId={}", shiftId);
        return toResult(saved);
    }

    @Override
    public ShiftResult open(String shiftId) {
        DoctorShift shift = requireShift(shiftId);
        shift.open();
        DoctorShift saved = doctorShiftRepository.save(shift);
        domainLogger.operation("恢复排班 shiftId={}", shiftId);
        return toResult(saved);
    }

    private DoctorShift requireShift(String shiftId) {
        return doctorShiftRepository.findById(new DoctorShiftId(shiftId))
                .orElseThrow(() -> new ShiftNotFoundException(shiftId));
    }

    private ShiftResult toResult(DoctorShift shift) {
        String doctorName = staffingQueryPort.findDoctor(shift.getDoctorId()).map(info -> info.getName()).orElse(null);
        String deptName = staffingQueryPort.findDepartmentName(shift.getDeptId()).orElse(null);
        return new ShiftResult(shift.getId().getValue(), shift.getDoctorId(), doctorName, shift.getDeptId(), deptName,
                shift.getDate(), shift.getPeriod(), shift.getTimeRange(), shift.getFee(), shift.getTotalQuota(),
                shift.getBookedQuota(), shift.getAvailableQuota(), shift.getStatus().name());
    }

}