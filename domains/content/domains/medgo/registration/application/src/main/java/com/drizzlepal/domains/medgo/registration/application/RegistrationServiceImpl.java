package com.drizzlepal.domains.medgo.registration.application;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.registration.application.command.CreateRegistrationCommand;
import com.drizzlepal.domains.medgo.registration.application.exception.RegistrationSessionRequiredException;
import com.drizzlepal.domains.medgo.registration.application.result.RegistrationResult;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderNotFoundException;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderOwnershipException;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrder;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderId;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfo;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPort;

/** 挂号服务实现（小程序端）。 */
public class RegistrationServiceImpl extends AbstractApplicationService implements RegistrationService {

    private final RegistrationOrderRepository registrationOrderRepository;

    private final RegistrationQueryService registrationQueryService;

    private final ShiftBookingPort shiftBookingPort;

    private final DomainLogger domainLogger;

    /**
     * 构造挂号服务实现。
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
    public RegistrationServiceImpl(RegistrationOrderRepository registrationOrderRepository,
            RegistrationQueryService registrationQueryService, ShiftBookingPort shiftBookingPort,
            DomainLogger domainLogger) {
        this.registrationOrderRepository = registrationOrderRepository;
        this.registrationQueryService = registrationQueryService;
        this.shiftBookingPort = shiftBookingPort;
        this.domainLogger = domainLogger;
    }

    @Override
    @Transactional
    public RegistrationResult create(CreateRegistrationCommand command) {
        if (command.getSessionId() == null || command.getSessionId().isBlank()) {
            throw new RegistrationSessionRequiredException();
        }
        ShiftBookingInfo info = shiftBookingPort.findByShiftId(command.getShiftId());
        shiftBookingPort.tryOccupy(command.getShiftId());
        RegistrationOrder order = new RegistrationOrder(
                new RegistrationOrderId(UUID.randomUUID().toString()), nextSerialNo(), command.getSessionId(),
                command.getPatientName(), command.getPatientPhone(), command.getPatientIdCard(), command.getGender(),
                info.getDeptId(), info.getDeptName(), info.getDoctorId(), info.getDoctorName(),
                info.getDoctorTitle(), info.getShiftId(), info.getDate(), info.getPeriod(), info.getFee(),
                command.getRemark());
        RegistrationOrder saved = registrationOrderRepository.save(order);
        domainLogger.operation("创建挂号单 orderId={} serialNo={} shiftId={} fee={}", saved.getId().getValue(),
                saved.getSerialNo(), saved.getShiftId(), saved.getFee());
        return toResult(saved);
    }

    @Override
    @Transactional
    public RegistrationResult pay(String orderId, String sessionId, String channel) {
        RegistrationOrder order = requireOwnedOrder(orderId, sessionId);
        order.pay(channel);
        RegistrationOrder saved = registrationOrderRepository.save(order);
        domainLogger.operation("挂号单支付 orderId={} channel={}", orderId, channel);
        return toResult(saved);
    }

    @Override
    @Transactional
    public RegistrationResult cancel(String orderId, String sessionId) {
        RegistrationOrder order = requireOwnedOrder(orderId, sessionId);
        order.cancel();
        shiftBookingPort.release(order.getShiftId());
        RegistrationOrder saved = registrationOrderRepository.save(order);
        domainLogger.operation("取消挂号 orderId={}", orderId);
        return toResult(saved);
    }

    @Override
    public RegistrationResult findById(String orderId, String sessionId) {
        RegistrationOrder order = requireOwnedOrder(orderId, sessionId);
        return toResult(order);
    }

    @Override
    public PageResult<RegistrationResult> listBySession(String sessionId, java.util.Set<RegistrationStatus> statuses,
            java.time.LocalDate dateFrom, int page, int size) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new RegistrationSessionRequiredException();
        }
        return registrationQueryService.listBySession(sessionId, statuses, dateFrom, page, size);
    }

    private RegistrationOrder requireOwnedOrder(String orderId, String sessionId) {
        RegistrationOrder order = registrationOrderRepository.findById(new RegistrationOrderId(orderId))
                .orElseThrow(() -> new RegistrationOrderNotFoundException(orderId));
        if (!order.getSessionId().equals(sessionId)) {
            throw new RegistrationOrderOwnershipException(orderId);
        }
        return order;
    }

    private String nextSerialNo() {
        return "R" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now());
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