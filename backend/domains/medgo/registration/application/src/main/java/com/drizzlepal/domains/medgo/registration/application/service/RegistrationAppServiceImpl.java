package com.drizzlepal.domains.medgo.registration.application.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.CreateRegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.exception.RegistrationSessionRequiredAppException;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderOwnershipExceptionDomainException;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrderDomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfoDomainValueObj;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPortDomainPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 挂号服务实现（小程序端）。 */
public class RegistrationAppServiceImpl implements RegistrationAppService, ApplicationService {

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
     * 构造挂号服务实现。
     *
     * @param registrationOrderRepository 挂号单仓储
     * @param shiftBookingPort            号源预约端口
     * @param domainLogger                  领域日志器
     */
    public RegistrationAppServiceImpl(RegistrationOrderRepositoryDomainRepository registrationOrderRepository,
            ShiftBookingPortDomainPort shiftBookingPort, DomainLogger domainLogger) {
        this.registrationOrderRepository = registrationOrderRepository;
        this.shiftBookingPort = shiftBookingPort;
        this.domainLogger = domainLogger;
    }

    @Override
    @Transactional
    public RegistrationAppDto create(CreateRegistrationAppDto command) {
        long start = System.currentTimeMillis();
        if (command.getSessionId() == null || command.getSessionId().isBlank()) {
            throw new RegistrationSessionRequiredAppException();
        }
        ShiftBookingInfoDomainValueObj info = shiftBookingPort.findByShiftId(command.getShiftId());
        shiftBookingPort.tryOccupy(command.getShiftId());
        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj(UUID.randomUUID().toString()), nextSerialNo(),
                command.getSessionId(), command.getPatientName(), command.getPatientPhone(), command.getPatientIdCard(),
                command.getGender(), info.getDeptId(), info.getDeptName(), info.getDoctorId(), info.getDoctorName(),
                info.getDoctorTitle(), info.getShiftId(), info.getDate(), info.getPeriod(), info.getFee(),
                command.getRemark());
        RegistrationOrderDomainAggregate saved = registrationOrderRepository.save(order);
        domainLogger.trace(System.currentTimeMillis() - start, "创建挂号单", Map.of("orderId", saved.getId().getValue(),
                "serialNo", saved.getSerialNo(), "shiftId", saved.getShiftId(), "fee", saved.getFee()));
        return toResult(saved);
    }

    @Override
    @Transactional
    public RegistrationAppDto pay(String orderId, String sessionId, String channel) {
        long start = System.currentTimeMillis();
        RegistrationOrderDomainAggregate order = requireOwnedOrder(orderId, sessionId);
        order.pay(channel);
        RegistrationOrderDomainAggregate saved = registrationOrderRepository.save(order);
        domainLogger.trace(System.currentTimeMillis() - start, "挂号单支付", Map.of("orderId", orderId, "channel", channel));
        return toResult(saved);
    }

    @Override
    @Transactional
    public RegistrationAppDto cancel(String orderId, String sessionId) {
        long start = System.currentTimeMillis();
        RegistrationOrderDomainAggregate order = requireOwnedOrder(orderId, sessionId);
        order.cancel();
        shiftBookingPort.release(order.getShiftId());
        RegistrationOrderDomainAggregate saved = registrationOrderRepository.save(order);
        domainLogger.trace(System.currentTimeMillis() - start, "取消挂号", Map.of("orderId", orderId));
        return toResult(saved);
    }

    @Override
    public RegistrationAppDto findById(String orderId, String sessionId) {
        RegistrationOrderDomainAggregate order = requireOwnedOrder(orderId, sessionId);
        return toResult(order);
    }

    @Override
    public PageResult<RegistrationAppDto> listBySession(String sessionId,
            java.util.Set<RegistrationStatusDomainEnum> statuses, java.time.LocalDate dateFrom, int page, int size) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new RegistrationSessionRequiredAppException();
        }
        PageResult<RegistrationOrderDomainAggregate> listBySession = registrationOrderRepository
                .listBySession(sessionId, statuses, dateFrom, page, size);
        return new PageResult<>(listBySession.getRecords().stream().map(this::toResult).toList(),
                listBySession.getTotal(), listBySession.getPage(), listBySession.getSize());
    }

    private RegistrationOrderDomainAggregate requireOwnedOrder(String orderId, String sessionId) {
        RegistrationOrderDomainAggregate order = registrationOrderRepository
                .findById(new RegistrationOrderIdDomainValueObj(orderId))
                .orElseThrow(() -> new RegistrationOrderNotFoundExceptionDomainException(orderId));
        if (!order.getSessionId().equals(sessionId)) {
            throw new RegistrationOrderOwnershipExceptionDomainException(orderId);
        }
        return order;
    }

    private String nextSerialNo() {
        return "R" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now());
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