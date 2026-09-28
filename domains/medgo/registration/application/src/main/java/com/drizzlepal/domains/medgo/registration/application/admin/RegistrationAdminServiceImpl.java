package com.drizzlepal.domains.medgo.registration.application.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.registration.application.RegistrationQueryService;
import com.drizzlepal.domains.medgo.registration.application.result.RegistrationResult;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderNotFoundException;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrder;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderId;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepository;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPort;

/** 挂号管理服务实现（后台管理端）。 */
public class RegistrationAdminServiceImpl extends AbstractApplicationService implements RegistrationAdminService {

    private final RegistrationOrderRepository registrationOrderRepository;

    private final RegistrationQueryService registrationQueryService;

    private final ShiftBookingPort shiftBookingPort;

    private final DomainLogger domainLogger;

    /**
     * 构造挂号管理服务实现。
     *
     * @param registrationOrderRepository
     *        挂号单仓储
     * @param registrationQueryService
     *        挂号单查询服务
     * @param shiftBookingPort
     *        号源预约端口
     * @param domainLogger
     *        领域日志
     */
    public RegistrationAdminServiceImpl(RegistrationOrderRepository registrationOrderRepository,
            RegistrationQueryService registrationQueryService, ShiftBookingPort shiftBookingPort,
            DomainLogger domainLogger) {
        this.registrationOrderRepository = registrationOrderRepository;
        this.registrationQueryService = registrationQueryService;
        this.shiftBookingPort = shiftBookingPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public PageResult<RegistrationResult> page(String keyword, RegistrationStatus status, String deptId,
            LocalDate dateFrom, int page, int size) {
        return registrationQueryService.page(keyword, status, deptId, dateFrom, page, size);
    }

    @Override
    @Transactional
    public RegistrationResult complete(String orderId) {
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

    private RegistrationResult toResult(RegistrationOrder order) {
        return new RegistrationResult(order.getId().getValue(), order.getSerialNo(), order.getSessionId(),
                order.getPatientName(), order.getPatientPhone(), order.getPatientIdCard(), order.getGender(),
                order.getDeptId(), order.getDeptName(), order.getDoctorId(), order.getDoctorName(),
                order.getDoctorTitle(), order.getShiftId(), order.getShiftDate(), order.getPeriod(), order.getFee(),
                order.getStatus().name(), order.getPayChannel(), order.getRemark(), order.getCreatedAt(),
                order.getPaidAt(), order.getCancelledAt());
    }

}