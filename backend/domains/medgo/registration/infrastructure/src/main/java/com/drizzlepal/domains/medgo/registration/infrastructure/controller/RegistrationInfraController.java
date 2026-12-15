package com.drizzlepal.domains.medgo.registration.infrastructure.controller;

import java.time.LocalDate;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.medgo.registration.application.dto.CreateRegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.exception.RegistrationSessionRequiredAppException;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAppService;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.infrastructure.controller.request.RegistrationCreateInfraRequest;
import com.drizzlepal.domains.medgo.registration.infrastructure.controller.response.PageInfraResult;
import com.drizzlepal.domains.medgo.registration.infrastructure.controller.response.RegistrationInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "挂号（小程序）")
@RestController
@RequestMapping("/api/medgo/registrations")
public class RegistrationInfraController implements InfrastructureController {

    /**
     * 挂号应用服务
     */
    private final RegistrationAppService registrationService;

    /**
     * 构造挂号控制器。
     *
     * @param registrationService 挂号服务
     */
    public RegistrationInfraController(RegistrationAppService registrationService) {
        this.registrationService = registrationService;
    }

    /**
     * 创建挂号单（校验号源并原子占号）。
     *
     * @param sessionId 用户会话标识（X-Session-Id 请求头）
     * @param request   创建挂号单请求
     * @return 挂号单响应
     */
    @Operation(summary = "创建挂号单")
    @TraceLog
    @RequirePermission("api.medgo.registration.create")
    @PostMapping
    public ResponseEntity<RegistrationInfraResult> create(
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @Valid @RequestBody RegistrationCreateInfraRequest request) {
        RegistrationAppDto result = registrationService.create(new CreateRegistrationAppDto(requireSession(sessionId),
                request.getShiftId(), request.getPatientName(), request.getPatientPhone(), request.getPatientIdCard(),
                request.getGender(), request.getRemark()));
        return ResponseEntity.ok(toResponse(result));
    }
    /** 支付。 */

    @Operation(summary = "模拟支付挂号单")
    @TraceLog
    @RequirePermission("api.medgo.registration.pay")
    @PutMapping("/{id}/pay")
    public ResponseEntity<RegistrationInfraResult> pay(@PathVariable String id,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @RequestParam(defaultValue = "WECHAT") String channel) {

        return ResponseEntity.ok(toResponse(registrationService.pay(id, requireSession(sessionId), channel)));
    }
    /** 取消。 */

    @Operation(summary = "取消挂号")
    @TraceLog
    @RequirePermission("api.medgo.registration.cancel")
    @PutMapping("/{id}/cancel")
    public ResponseEntity<RegistrationInfraResult> cancel(@PathVariable String id,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId) {

        return ResponseEntity.ok(toResponse(registrationService.cancel(id, requireSession(sessionId))));
    }
    /** 按ID查询。 */

    @Operation(summary = "查询挂号单详情")
    @TraceLog
    @RequirePermission("api.medgo.registration.detail")
    @GetMapping("/{id}")
    public ResponseEntity<RegistrationInfraResult> findById(@PathVariable String id,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId) {

        return ResponseEntity.ok(toResponse(registrationService.findById(id, requireSession(sessionId))));
    }

    /**
     * 分页查询用户挂号单。
     *
     * @param sessionId 用户会话标识
     * @param status    状态筛选（可为空）
     * @param dateFrom  起始出诊日期（可为空）
     * @param page      页码
     * @param size      每页大小
     * @return 挂号单分页响应
     */
    @Operation(summary = "分页查询用户挂号单")
    @TraceLog
    @RequirePermission("api.medgo.registration.page")
    @GetMapping
    public ResponseEntity<PageInfraResult<RegistrationInfraResult>> page(
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @RequestParam(required = false) RegistrationStatusDomainEnum status,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        Set<RegistrationStatusDomainEnum> statuses = status == null ? Set.of() : Set.of(status);
        PageResult<RegistrationAppDto> result = registrationService.listBySession(requireSession(sessionId), statuses,
                dateFrom, page, size);
        return ResponseEntity.ok(new PageInfraResult<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    private String requireSession(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new RegistrationSessionRequiredAppException();
        }
        return sessionId;
    }

    private RegistrationInfraResult toResponse(RegistrationAppDto result) {
        return new RegistrationInfraResult(result.getId(), result.getSerialNo(), result.getSessionId(),
                result.getPatientName(), result.getPatientPhone(), result.getPatientIdCard(), result.getGender(),
                result.getDeptId(), result.getDeptName(), result.getDoctorId(), result.getDoctorName(),
                result.getDoctorTitle(), result.getShiftId(), result.getDate(), result.getPeriod(), result.getFee(),
                result.getStatus(), result.getPayChannel(), result.getRemark(), result.getCreatedAt(),
                result.getPaidAt(), result.getCancelledAt());
    }

}