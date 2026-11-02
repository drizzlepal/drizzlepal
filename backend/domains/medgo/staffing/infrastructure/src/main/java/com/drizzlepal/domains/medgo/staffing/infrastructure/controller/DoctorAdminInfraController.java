package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppService;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request.DoctorCreateInfraRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request.DoctorUpdateInfraRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DoctorInfraResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.PageInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "医生管理")
@RestController
@RequestMapping("/api/admin/medgo/doctors")
public class DoctorAdminInfraController implements InfrastructureController {

    private final StaffingAdminAppService staffingAdminService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造医生管理控制器。
     *
     * @param staffingAdminService
     *        科室与医生管理服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public DoctorAdminInfraController(StaffingAdminAppService staffingAdminService,
            TokenContextProvider tokenContextProvider) {
        this.staffingAdminService = staffingAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询医生。
     *
     * @param deptId
     *        科室标识（可为空）
     * @param keyword
     *        姓名/职称关键字（可为空）
     * @param title
     *        职称筛选（可为空）
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @return 医生分页响应
     */
    @Operation(summary = "分页查询医生")
    @AuditLog(module = "medgo-staffing-admin", action = "page", targetType = "doctor")
    @GetMapping
    public ResponseEntity<PageInfraResult<DoctorInfraResult>> page(@RequestParam(required = false) String deptId,
            @RequestParam(required = false) String keyword, @RequestParam(required = false) DoctorTitleDomainEnum title,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/medgo/doctors page page={} size={} deptId={} keyword={} title={}",
                page, size, deptId, keyword, title);
        PageResult<DoctorAppDto> result = staffingAdminService.listDoctors(deptId, keyword, title, page, size);
        return ResponseEntity.ok(new PageInfraResult<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 创建医生。
     *
     * @param request
     *        创建医生请求
     * @return 医生响应
     */
    @Operation(summary = "创建医生")
    @AuditLog(module = "medgo-staffing", action = "create", targetType = "doctor")
    @PostMapping
    public ResponseEntity<DoctorInfraResult> create(@Valid @RequestBody DoctorCreateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/medgo/doctors create name={} deptId={}", request.getName(),
                request.getDeptId());
        return ResponseEntity.ok(toResponse(staffingAdminService.createDoctor(
                new CreateDoctorAppDto(request.getDeptId(), request.getName(), request.getTitle(), request.getSkills(),
                        request.getIntro(), request.getAvatar(), request.isAccepting(), request.getStudioId()))));
    }

    /**
     * 更新医生。
     *
     * @param id
     *        医生标识
     * @param request
     *        更新医生请求
     * @return 医生响应
     */
    @Operation(summary = "更新医生")
    @AuditLog(module = "medgo-staffing", action = "update", targetType = "doctor")
    @PutMapping("/{id}")
    public ResponseEntity<DoctorInfraResult> update(@PathVariable String id,
            @Valid @RequestBody DoctorUpdateInfraRequest request) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/doctors/{id} update id={}", id);
        return ResponseEntity.ok(toResponse(staffingAdminService.updateDoctor(new UpdateDoctorAppDto(id,
                request.getDeptId(), request.getName(), request.getTitle(), request.getSkills(), request.getIntro(),
                request.getAvatar(), request.isAccepting(), request.getStudioId()))));
    }

    /**
     * 设置医生接诊状态。
     *
     * @param id
     *        医生标识
     * @param accepting
     *        是否接诊
     * @return 医生响应
     */
    @Operation(summary = "设置医生接诊状态")
    @AuditLog(module = "medgo-staffing", action = "setAccepting", targetType = "doctor")
    @PutMapping("/{id}/accepting")
    public ResponseEntity<DoctorInfraResult> setAccepting(@PathVariable String id,
            @RequestParam(defaultValue = "true") boolean accepting) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/doctors/{id}/accepting id={} accepting={}", id, accepting);
        return ResponseEntity.ok(toResponse(staffingAdminService.setDoctorAccepting(id, accepting)));
    }

    /**
     * 删除医生（软删除）。
     *
     * @param id
     *        医生标识
     * @return 空响应
     */
    @Operation(summary = "删除医生")
    @AuditLog(module = "medgo-staffing", action = "delete", targetType = "doctor")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/medgo/doctors/{id} delete id={}", id);
        staffingAdminService.deleteDoctor(id);
        return ResponseEntity.noContent().build();
    }

    private DoctorInfraResult toResponse(DoctorAppDto result) {
        return new DoctorInfraResult(result.getId(), result.getDeptId(), result.getDeptName(), result.getName(),
                result.getTitle().name(), result.getTitleLabel(), result.getSkills(), result.getIntro(),
                result.getAvatar(), result.getRating(), result.getBrowseCount(), result.isAccepting(),
                result.getStudioId());
    }

    private void requireOperator() {
        tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}