package com.drizzlepal.domains.medgo.registration.application.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderNotFoundException;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrder;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderId;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepository;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 挂号管理服务实现（后台管理端）。 */
public class RegistrationAdminAppServiceImpl implements RegistrationAdminAppService, ApplicationService {

    private final RegistrationOrderRepository registrationOrderRepository;

    private final ShiftBookingPort shiftBookingPort;

    private final DomainLogger domainLogger;

    public RegistrationAdminAppServiceImpl(RegistrationOrderRepository registrationOrderRepository,
            ShiftBookingPort shiftBookingPort, DomainLogger domainLogger) {
        this.registrationOrderRepository = registrationOrderRepository;
        this.shiftBookingPort = shiftBookingPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public PageResult<RegistrationAppDto> page(String keyword, RegistrationStatus status, String deptId,
            LocalDate dateFrom, int page, int size) {
        PageResult<RegistrationOrder> registrationOrderPage = registrationOrderRepository.page(keyword, status, deptId,
                dateFrom, page, size);
        return new PageResult<>(registrationOrderPage.getRecords().stream().map(this::toResult).toList(),
                registrationOrderPage.getTotal(), page, size);
    }

    @Override
    @Transactional
    public RegistrationAppDto complete(String orderId) {
        RegistrationOrder order = requireOrder(orderId);
        order.complete();
        RegistrationOrder saved = registrationOrderRepository.save(order);
        domainLogger.operation("完成就诊 orderId={}", orderId);
        return toResult(saved);
    }

    @Override
    @Transactional
    public int refundByShift(String shiftId) {
        List<RegistrationOrder> orders = registrationOrderRepository.findByShiftIdAndStatusIn(shiftId,
                List.of(RegistrationStatus.PENDING, RegistrationStatus.PAID));
        int refunded = 0;
        for (RegistrationOrder order : orders) {
            order.closeAsRefund();
            shiftBookingPort.release(order.getShiftId());
            registrationOrderRepository.save(order);
            refunded++;
        }
        domainLogger.operation("停诊退号 shiftId={} refunded={}", shiftId, refunded);
        return refunded;
    }

    private RegistrationOrder requireOrder(String orderId) {
        return registrationOrderRepository.findById(new RegistrationOrderId(orderId))
                .orElseThrow(() -> new RegistrationOrderNotFoundException(orderId));
    }

    private RegistrationAppDto toResult(RegistrationOrder order) {
        return new RegistrationAppDto(order.getId().getValue(), order.getSerialNo(), order.getSessionId(),
                order.getPatientName(), order.getPatientPhone(), order.getPatientIdCard(), order.getGender(),
                order.getDeptId(), order.getDeptName(), order.getDoctorId(), order.getDoctorName(),
                order.getDoctorTitle(), order.getShiftId(), order.getShiftDate(), order.getPeriod(), order.getFee(),
                order.getStatus().name(), order.getPayChannel(), order.getRemark(), order.getCreatedAt(),
                order.getPaidAt(), order.getCancelledAt());
    }

}