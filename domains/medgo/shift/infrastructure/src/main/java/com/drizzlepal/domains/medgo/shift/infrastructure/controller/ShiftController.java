package com.drizzlepal.domains.medgo.shift.infrastructure.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.medgo.shift.application.ShiftQueryService;
import com.drizzlepal.domains.medgo.shift.application.result.ShiftResult;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto.PageResponse;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto.ShiftResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "号源排班查询（小程序）")
@RestController
@RequestMapping("/api/medgo/shifts")
public class ShiftController extends AbstractInfrastructureController {

    private final ShiftQueryService shiftQueryService;

    /**
     * 构造号源排班查询控制器。
     *
     * @param shiftQueryService
     *        号源排班查询服务
     */
    public ShiftController(ShiftQueryService shiftQueryService) {
        this.shiftQueryService = shiftQueryService;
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
    @GetMapping
    public ResponseEntity<PageResponse<ShiftResponse>> page(@RequestParam(required = false) String doctorId,
            @RequestParam(required = false) String deptId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        LogUtils.interfaceLog("接口调用 GET /api/medgo/shifts page page={} size={} doctorId={} deptId={} date={}",
                page, size, doctorId, deptId, date);
        PageResult<ShiftResult> result = shiftQueryService.page(doctorId, deptId, date, date, page, size);
        return ResponseEntity.ok(new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    private ShiftResponse toResponse(ShiftResult result) {
        return new ShiftResponse(result.getId(), result.getDoctorId(), result.getDoctorName(), result.getDeptId(),
                result.getDeptName(), result.getDate(), result.getPeriod(), result.getTimeRange(), result.getFee(),
                result.getTotalQuota(), result.getBookedQuota(), result.getAvailableQuota(), result.getStatus());
    }

}