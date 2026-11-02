package com.drizzlepal.domains.medgo.shift.infrastructure.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.medgo.shift.application.dto.ShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppService;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.response.PageInfraResult;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.response.ShiftInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "号源排班查询（小程序）")
@RestController
@RequestMapping("/api/medgo/shifts")
public class ShiftInfraController implements InfrastructureController {

    private final ShiftAdminAppService shiftAdminService;

    public ShiftInfraController(ShiftAdminAppService shiftAdminService) {
        this.shiftAdminService = shiftAdminService;
    }

    /**
     * 分页查询号源排班。
     *
     * @param doctorId
     *        医生标识（可为空）
     * @param deptId
     *        科室标识（可为空）
     * @param date
     *        指定出诊日期（可为空）
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @return 号源排班分页响应
     */
    @Operation(summary = "分页查询号源排班")
    @AuditLog(module = "medgo-shift", action = "page", targetType = "shift")
    @GetMapping
    public ResponseEntity<PageInfraResult<ShiftInfraResult>> page(@RequestParam(required = false) String doctorId,
            @RequestParam(required = false) String deptId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        LogUtils.interfaceLog("接口调用 GET /api/medgo/shifts page page={} size={} doctorId={} deptId={} date={}", page,
                size, doctorId, deptId, date);
        PageResult<ShiftAppDto> result = shiftAdminService.page(doctorId, deptId, date, date, page, size);
        return ResponseEntity.ok(new PageInfraResult<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    private ShiftInfraResult toResponse(ShiftAppDto result) {
        return new ShiftInfraResult(result.getId(), result.getDoctorId(), result.getDoctorName(), result.getDeptId(),
                result.getDeptName(), result.getDate(), result.getPeriod(), result.getTimeRange(), result.getFee(),
                result.getTotalQuota(), result.getBookedQuota(), result.getAvailableQuota(), result.getStatus());
    }

}