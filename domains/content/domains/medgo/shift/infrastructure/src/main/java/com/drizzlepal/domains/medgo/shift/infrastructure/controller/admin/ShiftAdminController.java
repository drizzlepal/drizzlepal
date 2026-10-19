package com.drizzlepal.domains.medgo.shift.infrastructure.controller.admin;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.medgo.shift.application.admin.ShiftAdminService;
import com.drizzlepal.domains.medgo.shift.application.command.GenerateShiftCommand;
import com.drizzlepal.domains.medgo.shift.application.command.UpdateShiftCommand;
import com.drizzlepal.domains.medgo.shift.application.result.ShiftResult;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto.PageResponse;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto.ShiftGenerateRequest;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto.ShiftGenerateResponse;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto.ShiftResponse;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto.ShiftUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "号源排班管理")
@RestController
@RequestMapping("/api/admin/medgo/shifts")
public class ShiftAdminController extends AbstractInfrastructureController {

    private final ShiftAdminService shiftAdminService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造号源排班管理控制器。
     *
     * @param shiftAdminService
     *        号源排班管理服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ShiftAdminController(ShiftAdminService shiftAdminService, TokenContextProvider tokenContextProvider) {
        this.shiftAdminService = shiftAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 批量生成号源排班（按医生与日期区间）。
     *
     * @param request
     *        生成排班请求
     * @return 生成数量响应
     */
    @Operation(summary = "生成排班")
    @AuditLog(module = "medgo-shift", action = "generate", targetType = "shift")
    @PostMapping("/generate")
    public ResponseEntity<ShiftGenerateResponse> generate(@Valid @RequestBody ShiftGenerateRequest request) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 POST /api/admin/medgo/shifts/generate doctorId={} startDate={} days={}",
                request.getDoctorId(), request.getStartDate(), request.getDays());
        int created = shiftAdminService.generate(new GenerateShiftCommand(request.getDoctorId(),
                request.getStartDate(), request.getDays(), request.getPeriods(), request.getTimeRange(),
                request.getFee(), request.getTotalQuota()));
        return ResponseEntity.ok(new ShiftGenerateResponse(created));
    }

    /**
     * 分页查询号源排班。
     *
     * @param doctorId
     *        医生标识（可为空）
     * @param deptId
     *        科室标识（可为空）
     * @param dateFrom
     *        起始日期（可为空）
     * @param dateTo
     *        结束日期（可为空）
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
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        requireOperator();
        LogUtils.interfaceLog(
                "接口调用 GET /api/admin/medgo/shifts page page={} size={} doctorId={} deptId={} dateFrom={} dateTo={}",
                page, size, doctorId, deptId, dateFrom, dateTo);
        PageResult<ShiftResult> result = shiftAdminService.page(doctorId, deptId, dateFrom, dateTo, page, size);
        return ResponseEntity.ok(new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 更新排班信息（时段/费用/号量）。
     *
     * @param id
     *        号源排班标识
     * @param request
     *        更新排班请求
     * @return 号源排班响应
     */
    @Operation(summary = "更新排班")
    @AuditLog(module = "medgo-shift", action = "update", targetType = "shift")
    @PutMapping("/{id}")
    public ResponseEntity<ShiftResponse> update(@PathVariable String id,
            @Valid @RequestBody ShiftUpdateRequest request) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/shifts/{id} update id={}", id);
        return ResponseEntity.ok(toResponse(shiftAdminService.update(new UpdateShiftCommand(id, request.getTimeRange(),
                request.getFee(), request.getTotalQuota()))));
    }

    /**
     * 停诊排班（不可再预约）。
     *
     * @param id
     *        号源排班标识
     * @return 号源排班响应
     */
    @Operation(summary = "停诊排班")
    @AuditLog(module = "medgo-shift", action = "close", targetType = "shift")
    @PutMapping("/{id}/close")
    public ResponseEntity<ShiftResponse> close(@PathVariable String id) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/shifts/{id}/close id={}", id);
        return ResponseEntity.ok(toResponse(shiftAdminService.close(id)));
    }

    /**
     * 恢复排班为开放。
     *
     * @param id
     *        号源排班标识
     * @return 号源排班响应
     */
    @Operation(summary = "恢复排班")
    @AuditLog(module = "medgo-shift", action = "open", targetType = "shift")
    @PutMapping("/{id}/open")
    public ResponseEntity<ShiftResponse> open(@PathVariable String id) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/shifts/{id}/open id={}", id);
        return ResponseEntity.ok(toResponse(shiftAdminService.open(id)));
    }

    private ShiftResponse toResponse(ShiftResult result) {
        return new ShiftResponse(result.getId(), result.getDoctorId(), result.getDoctorName(), result.getDeptId(),
                result.getDeptName(), result.getDate(), result.getPeriod(), result.getTimeRange(), result.getFee(),
                result.getTotalQuota(), result.getBookedQuota(), result.getAvailableQuota(), result.getStatus());
    }

    private void requireOperator() {
        tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}