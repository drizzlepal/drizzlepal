package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.admin;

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

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.medgo.staffing.application.admin.StaffingAdminService;
import com.drizzlepal.domains.medgo.staffing.application.command.CreateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.command.UpdateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.result.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.dto.DepartmentCreateRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.dto.DepartmentResponse;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.dto.DepartmentUpdateRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "科室管理")
@RestController
@RequestMapping("/api/admin/medgo/departments")
public class DepartmentAdminController extends AbstractInfrastructureController {

    private final StaffingAdminService staffingAdminService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造科室管理控制器。
     *
     * @param staffingAdminService
     *        科室与医生管理服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public DepartmentAdminController(StaffingAdminService staffingAdminService,
            TokenContextProvider tokenContextProvider) {
        this.staffingAdminService = staffingAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询科室。
     *
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @return 科室分页响应
     */
    @Operation(summary = "分页查询科室")
    @GetMapping
    public ResponseEntity<PageResponse<DepartmentResponse>> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 GET /api/admin/medgo/departments page page={} size={}", page, size);
        PageResult<DepartmentResult> result = staffingAdminService.listDepartments(page, size);
        return ResponseEntity.ok(new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 创建科室。
     *
     * @param request
     *        创建科室请求
     * @return 科室响应
     */
    @Operation(summary = "创建科室")
    @AuditLog(module = "medgo-staffing", action = "create", targetType = "department")
    @PostMapping
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentCreateRequest request) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 POST /api/admin/medgo/departments create name={}", request.getName());
        return ResponseEntity.ok(toResponse(staffingAdminService
                .createDepartment(new CreateDepartmentCommand(request.getName(), request.getAlias(),
                        request.getDescription(), request.getSort()))));
    }

    /**
     * 更新科室。
     *
     * @param id
     *        科室标识
     * @param request
     *        更新科室请求
     * @return 科室响应
     */
    @Operation(summary = "更新科室")
    @AuditLog(module = "medgo-staffing", action = "update", targetType = "department")
    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponse> update(@PathVariable String id,
            @Valid @RequestBody DepartmentUpdateRequest request) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/medgo/departments/{id} update id={}", id);
        return ResponseEntity.ok(toResponse(staffingAdminService
                .updateDepartment(new UpdateDepartmentCommand(id, request.getName(), request.getAlias(),
                        request.getDescription(), request.getSort()))));
    }

    /**
     * 删除科室（软删除）。
     *
     * @param id
     *        科室标识
     * @return 空响应
     */
    @Operation(summary = "删除科室")
    @AuditLog(module = "medgo-staffing", action = "delete", targetType = "department")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        requireOperator();
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/medgo/departments/{id} delete id={}", id);
        staffingAdminService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }

    private DepartmentResponse toResponse(DepartmentResult result) {
        return new DepartmentResponse(result.getId(), result.getName(), result.getAlias(), result.getDescription(),
                result.getSort());
    }

    private void requireOperator() {
        tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}