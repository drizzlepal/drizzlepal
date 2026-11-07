package com.drizzlepal.domains.medgo.shift.application.service;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.shift.application.dto.GenerateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.ShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.UpdateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 号源排班管理服务实现。 */
public class ShiftAdminAppServiceImpl implements ShiftAdminAppService, ApplicationService {

    /**
     * 号源排班仓储
     */
    private final DoctorShiftRepositoryDomainRepository doctorShiftRepository;

    /**
     * 科室查询端口
     */
    private final StaffingQueryPortDomainPort staffingQueryPort;

    /**
     * 领域日志器
     */
    private final DomainLogger domainLogger;

    /**
     * 构造号源排班管理服务实现。
     *
     * @param doctorShiftRepository 号源排班仓储
     * @param staffingQueryPort     科室查询端口
     * @param domainLogger          领域日志器
     */
    public ShiftAdminAppServiceImpl(DoctorShiftRepositoryDomainRepository doctorShiftRepository,
            StaffingQueryPortDomainPort staffingQueryPort, DomainLogger domainLogger) {
        this.doctorShiftRepository = doctorShiftRepository;
        this.staffingQueryPort = staffingQueryPort;
        this.domainLogger = domainLogger;
    }

    @Override
    @Transactional
    public int generate(GenerateShiftAppDto command) {
        long start = System.currentTimeMillis();
        String deptId = staffingQueryPort.findDoctor(command.getDoctorId())
                .orElseThrow(() -> new DoctorNotFoundDomainException(command.getDoctorId())).getDeptId();
        int created = 0;
        for (int day = 0; day < command.getDays(); day++) {
            LocalDate date = command.getStartDate().plusDays(day);
            for (var period : command.getPeriods()) {
                if (doctorShiftRepository.existsByDoctorIdAndDateAndPeriod(command.getDoctorId(), date, period)) {
                    continue;
                }
                DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                        new DoctorShiftIdDomainValueObj(UUID.randomUUID().toString()), command.getDoctorId(), deptId,
                        date, period, command.getTimeRange(), command.getFee(), command.getTotalQuota());
                doctorShiftRepository.save(shift);
                created++;
            }
        }
        domainLogger.trace(System.currentTimeMillis() - start, "生成排班", Map.of("doctorId", command.getDoctorId(),
                "startDate", command.getStartDate(), "days", command.getDays(), "created", created));
        return created;
    }

    @Override
    public PageResult<ShiftAppDto> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size) {
        PageResult<DoctorShiftDomainAggregate> doctorPageResult = doctorShiftRepository.page(doctorId, deptId, dateFrom,
                dateTo, page, size);
        return new PageResult<>(doctorPageResult.getRecords().stream().map(this::toResult).toList(),
                doctorPageResult.getTotal(), doctorPageResult.getPage(), doctorPageResult.getSize());
    }

    @Override
    public ShiftAppDto update(UpdateShiftAppDto command) {
        long start = System.currentTimeMillis();
        DoctorShiftDomainAggregate shift = requireShift(command.getId());
        shift.updateInfo(command.getTimeRange(), command.getFee(), command.getTotalQuota());
        DoctorShiftDomainAggregate saved = doctorShiftRepository.save(shift);
        domainLogger.trace(System.currentTimeMillis() - start, "更新排班",
                Map.of("shiftId", saved.getId().getValue(), "totalQuota", saved.getTotalQuota()));
        return toResult(saved);
    }

    @Override
    public ShiftAppDto close(String shiftId) {
        long start = System.currentTimeMillis();
        DoctorShiftDomainAggregate shift = requireShift(shiftId);
        shift.close();
        DoctorShiftDomainAggregate saved = doctorShiftRepository.save(shift);
        domainLogger.trace(System.currentTimeMillis() - start, "停诊排班", Map.of("shiftId", shiftId));
        return toResult(saved);
    }

    @Override
    public ShiftAppDto open(String shiftId) {
        long start = System.currentTimeMillis();
        DoctorShiftDomainAggregate shift = requireShift(shiftId);
        shift.open();
        DoctorShiftDomainAggregate saved = doctorShiftRepository.save(shift);
        domainLogger.trace(System.currentTimeMillis() - start, "恢复排班", Map.of("shiftId", shiftId));
        return toResult(saved);
    }

    private DoctorShiftDomainAggregate requireShift(String shiftId) {
        return doctorShiftRepository.findById(new DoctorShiftIdDomainValueObj(shiftId))
                .orElseThrow(() -> new ShiftNotFoundExceptionDomainException(shiftId));
    }

    private ShiftAppDto toResult(DoctorShiftDomainAggregate shift) {
        String doctorName = staffingQueryPort.findDoctor(shift.getDoctorId()).map(info -> info.getName())
                .orElseGet(() -> null);
        String deptName = staffingQueryPort.findDepartmentName(shift.getDeptId()).orElseGet(() -> null);
        return new ShiftAppDto(shift.getId().getValue(), shift.getDoctorId(), doctorName, shift.getDeptId(), deptName,
                shift.getDate(), shift.getPeriod(), shift.getTimeRange(), shift.getFee(), shift.getTotalQuota(),
                shift.getBookedQuota(), shift.getAvailableQuota(), shift.getStatus().name());
    }

}