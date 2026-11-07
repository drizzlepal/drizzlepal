package com.drizzlepal.domains.medgo.registration.application.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrderDomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPortDomainPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 挂号管理服务实现（后台管理端）。 */
public class RegistrationAdminAppServiceImpl implements RegistrationAdminAppService, ApplicationService {

    /**
     * 挂号单仓储
     */
    private final RegistrationOrderRepositoryDomainRepository registrationOrderRepository;

    /**
     * 号源预约端口
     */
    private final ShiftBookingPortDomainPort shiftBookingPort;

    /**
     * 领域日志器
     */
    private final DomainLogger domainLogger;

    /**
     * 构造挂号管理服务实现。
     *
     * @param registrationOrderRepository 挂号单仓储
     * @param shiftBookingPort            号源预约端口
     * @param domainLogger                  领域日志器
     */
    public RegistrationAdminAppServiceImpl(RegistrationOrderRepositoryDomainRepository registrationOrderRepository,
            ShiftBookingPortDomainPort shiftBookingPort, DomainLogger domainLogger) {
        this.registrationOrderRepository = registrationOrderRepository;
        this.shiftBookingPort = shiftBookingPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public PageResult<RegistrationAppDto> page(String keyword, RegistrationStatusDomainEnum status, String deptId,
            LocalDate dateFrom, int page, int size) {
        PageResult<RegistrationOrderDomainAggregate> registrationOrderPage = registrationOrderRepository.page(keyword,
                status, deptId, dateFrom, page, size);
        return new PageResult<>(registrationOrderPage.getRecords().stream().map(this::toResult).toList(),
                registrationOrderPage.getTotal(), page, size);
    }

    @Override
    @Transactional
    public RegistrationAppDto complete(String orderId) {
        long start = System.currentTimeMillis();
        RegistrationOrderDomainAggregate order = requireOrder(orderId);
        order.complete();
        RegistrationOrderDomainAggregate saved = registrationOrderRepository.save(order);
        domainLogger.trace(System.currentTimeMillis() - start, "完成就诊", Map.of("orderId", orderId));
        return toResult(saved);
    }

    @Override
    @Transactional
    public int refundByShift(String shiftId) {
        long start = System.currentTimeMillis();
        List<RegistrationOrderDomainAggregate> orders = registrationOrderRepository.findByShiftIdAndStatusIn(shiftId,
                List.of(RegistrationStatusDomainEnum.PENDING, RegistrationStatusDomainEnum.PAID));
        int refunded = 0;
        for (RegistrationOrderDomainAggregate order : orders) {
            order.closeAsRefund();
            shiftBookingPort.release(order.getShiftId());
            registrationOrderRepository.save(order);
            refunded++;
        }
        domainLogger.trace(System.currentTimeMillis() - start, "停诊退号",
                Map.of("shiftId", shiftId, "refunded", refunded));
        return refunded;
    }

    private RegistrationOrderDomainAggregate requireOrder(String orderId) {
        return registrationOrderRepository.findById(new RegistrationOrderIdDomainValueObj(orderId))
                .orElseThrow(() -> new RegistrationOrderNotFoundExceptionDomainException(orderId));
    }

    private RegistrationAppDto toResult(RegistrationOrderDomainAggregate order) {
        return new RegistrationAppDto(order.getId().getValue(), order.getSerialNo(), order.getSessionId(),
                order.getPatientName(), order.getPatientPhone(), order.getPatientIdCard(), order.getGender(),
                order.getDeptId(), order.getDeptName(), order.getDoctorId(), order.getDoctorName(),
                order.getDoctorTitle(), order.getShiftId(), order.getShiftDate(), order.getPeriod(), order.getFee(),
                order.getStatus().name(), order.getPayChannel(), order.getRemark(), order.getCreatedAt(),
                order.getPaidAt(), order.getCancelledAt());
    }

}