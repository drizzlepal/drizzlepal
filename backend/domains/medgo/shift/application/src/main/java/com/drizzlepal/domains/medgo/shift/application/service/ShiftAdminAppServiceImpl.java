package com.drizzlepal.domains.medgo.shift.application.service;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundException;
import com.drizzlepal.domains.medgo.shift.application.dto.GenerateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.ShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.UpdateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftNotFoundException;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 号源排班管理服务实现。 */
public class ShiftAdminAppServiceImpl implements ShiftAdminAppService, ApplicationService {

    private final DoctorShiftRepository doctorShiftRepository;

    private final StaffingQueryPort staffingQueryPort;

    private final DomainLogger domainLogger;

    public ShiftAdminAppServiceImpl(DoctorShiftRepository doctorShiftRepository, StaffingQueryPort staffingQueryPort,
            DomainLogger domainLogger) {
        this.doctorShiftRepository = doctorShiftRepository;
        this.staffingQueryPort = staffingQueryPort;
        this.domainLogger = domainLogger;
    }

    @Override
    @Transactional
    public int generate(GenerateShiftAppDto command) {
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
    public PageResult<ShiftAppDto> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size) {
        PageResult<DoctorShift> doctorPageResult = doctorShiftRepository.page(doctorId, deptId, dateFrom, dateTo, page,
                size);
        return new PageResult<>(doctorPageResult.getRecords().stream().map(this::toResult).toList(),
                doctorPageResult.getTotal(), doctorPageResult.getPage(), doctorPageResult.getSize());
    }

    @Override
    public ShiftAppDto update(UpdateShiftAppDto command) {
        DoctorShift shift = requireShift(command.getId());
        shift.updateInfo(command.getTimeRange(), command.getFee(), command.getTotalQuota());
        DoctorShift saved = doctorShiftRepository.save(shift);
        domainLogger.operation("更新排班 shiftId={} totalQuota={}", saved.getId().getValue(), saved.getTotalQuota());
        return toResult(saved);
    }

    @Override
    public ShiftAppDto close(String shiftId) {
        DoctorShift shift = requireShift(shiftId);
        shift.close();
        DoctorShift saved = doctorShiftRepository.save(shift);
        domainLogger.operation("停诊排班 shiftId={}", shiftId);
        return toResult(saved);
    }

    @Override
    public ShiftAppDto open(String shiftId) {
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

    private ShiftAppDto toResult(DoctorShift shift) {
        String doctorName = staffingQueryPort.findDoctor(shift.getDoctorId()).map(info -> info.getName()).orElse(null);
        String deptName = staffingQueryPort.findDepartmentName(shift.getDeptId()).orElse(null);
        return new ShiftAppDto(shift.getId().getValue(), shift.getDoctorId(), doctorName, shift.getDeptId(), deptName,
                shift.getDate(), shift.getPeriod(), shift.getTimeRange(), shift.getFee(), shift.getTotalQuota(),
                shift.getBookedQuota(), shift.getAvailableQuota(), shift.getStatus().name());
    }

}