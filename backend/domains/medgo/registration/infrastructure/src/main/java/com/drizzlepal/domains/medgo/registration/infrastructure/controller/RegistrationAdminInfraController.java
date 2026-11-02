package com.drizzlepal.domains.medgo.registration.infrastructure.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminAppService;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.infrastructure.controller.response.PageInfraResult;
import com.drizzlepal.domains.medgo.registration.infrastructure.controller.response.RegistrationRefundInfraResult;
import com.drizzlepal.domains.medgo.registration.infrastructure.controller.response.RegistrationInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "挂号管理")
@RestController
@RequestMapping("/api/admin/medgo/registrations")
public class RegistrationAdminInfraController implements InfrastructureController {

    private final RegistrationAdminAppService registrationAdminService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造挂号管理控制器。
     *
     * @param registrationAdminService
     *        挂号管理服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public RegistrationAdminInfraController(RegistrationAdminAppService registrationAdminService,
            TokenContextProvider tokenContextProvider) {
        this.registrationAdminService = registrationAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询挂号单。
     *
     * @param keyword
     *        流水号/患者/医生关键字（可为空）
     * @param status
     *        状态筛选（可为空）
     * @param deptId
     *        科室标识（可为空）
     * @param dateFrom
     *        起始出诊日期（可为空）
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @return 挂号单分页响应
     */
    @Operation(summary = "分页查询挂号单")
    @AuditLog(module = "medgo-registration-admin", action = "page", targetType = "registration")
    @GetMapping
    public ResponseEntity<PageInfraResult<RegistrationInfraResult>> page(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) RegistrationStatusDomainEnum status,
            @RequestParam(required = false) String deptId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        requireOperator();
        LogUtils.interfaceLog(
                "接口调用 GET /api/admin/medgo/registrations page page={} size={} keyword={} status={} deptId={} "
                        + "dateFrom={}",
                page, size, keyword, status, deptId, dateFrom);
        PageResult<RegistrationAppDto> result = registrationAdminService.page(keyword, status, deptId, dateFrom, page,
                size);
        return ResponseEntity.ok(new PageInfraResult<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 完成就诊（PAID → COMPLETED）。
     *
     * @param id
     *        挂号单标识
     * @return 挂号单响应
     */
    @Operation(summary = "完成就诊")
    @AuditLog(module = "medgo-registration", action = "complete", targetType = "registration")
    @PutMapping("/{id}/complete")
    public ResponseEntity<RegistrationInfraResult> complete(@PathVariable String id) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/registrations/{id}/complete id={}", id);
        return ResponseEntity.ok(toResponse(registrationAdminService.complete(id)));
    }

    /**
     * 停诊退号：批量关闭该号源下的有效挂号单并释放号源。
     *
     * @param shiftId
     *        号源排班标识
     * @return 退号数量响应
     */
    @Operation(summary = "停诊退号（释放对应号源）")
    @AuditLog(module = "medgo-registration", action = "refundByShift", targetType = "registration")
    @PutMapping("/refund-shift/{shiftId}")
    public ResponseEntity<RegistrationRefundInfraResult> refundByShift(@PathVariable String shiftId) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/registrations/refund-shift/{shiftId} shiftId={}", shiftId);
        return ResponseEntity.ok(new RegistrationRefundInfraResult(registrationAdminService.refundByShift(shiftId)));
    }

    private RegistrationInfraResult toResponse(RegistrationAppDto result) {
        return new RegistrationInfraResult(result.getId(), result.getSerialNo(), result.getSessionId(),
                result.getPatientName(), result.getPatientPhone(), result.getPatientIdCard(), result.getGender(),
                result.getDeptId(), result.getDeptName(), result.getDoctorId(), result.getDoctorName(),
                result.getDoctorTitle(), result.getShiftId(), result.getDate(), result.getPeriod(), result.getFee(),
                result.getStatus(), result.getPayChannel(), result.getRemark(), result.getCreatedAt(),
                result.getPaidAt(), result.getCancelledAt());
    }

    private void requireOperator() {
        tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}