package com.drizzlepal.domains.auth.infrastructure.controller;

import java.util.List;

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
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAppService;
import com.drizzlepal.domains.auth.application.dto.CreateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyImpactAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.ImportDataPermissionPoliciesAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.infrastructure.controller.request.DataPermissionPolicyCreateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.DataPermissionPolicyImportInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.DataPermissionPolicyUpdateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.DataPermissionPolicyImpactInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.DataPermissionPolicyPageInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.DataPermissionPolicyInfraResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "数据权限策略管理")
@RestController
@RequestMapping("/api/admin/data-permission-policies")
public class DataPermissionPolicyAdminInfraController implements InfrastructureController {

    private final DataPermissionPolicyAppService dataPermissionPolicyAdminService;

    private final TokenContextProvider tokenContextProvider;

    public DataPermissionPolicyAdminInfraController(DataPermissionPolicyAppService dataPermissionPolicyAdminService,
            TokenContextProvider tokenContextProvider) {
        this.dataPermissionPolicyAdminService = dataPermissionPolicyAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建数据权限策略。
     *
     * @param request
     *        创建请求
     * @return 创建后的数据权限策略
     */
    @Operation(summary = "创建数据权限策略")
    @AuditLog(module = "auth-data-permission", action = "create", targetType = "data-permission")
    @PostMapping
    public ResponseEntity<DataPermissionPolicyInfraResult> create(
            @Valid @RequestBody DataPermissionPolicyCreateInfraRequest request) {
        LogUtils.interfaceLog(
                "接口调用 POST /api/admin/data-permission-policies create id={} roleId={} resourceId={} scopeType={}",
                request.getId(), request.getRoleId(), request.getResourceId(), request.getScopeType());
        DataPermissionPolicyAppDto result = dataPermissionPolicyAdminService
                .create(new CreateDataPermissionPolicyAppDto(request.getId(), request.getRoleId(),
                        request.getResourceId(), request.getScopeType(), request.getScopeValues()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新数据权限策略。
     *
     * @param id
     *        策略编码
     * @param request
     *        更新请求
     * @return 更新后的数据权限策略
     */
    @Operation(summary = "更新数据权限策略")
    @AuditLog(module = "auth-data-permission", action = "update", targetType = "data-permission")
    @PutMapping("/{id}")
    public ResponseEntity<DataPermissionPolicyInfraResult> update(@PathVariable String id,
            @Valid @RequestBody DataPermissionPolicyUpdateInfraRequest request) {
        LogUtils.interfaceLog(
                "接口调用 PUT /api/admin/data-permission-policies/{id} update id={} roleId={} resourceId={} scopeType={}",
                id, request.getRoleId(), request.getResourceId(), request.getScopeType());
        DataPermissionPolicyAppDto result = dataPermissionPolicyAdminService
                .update(new UpdateDataPermissionPolicyAppDto(id, request.getRoleId(), request.getResourceId(),
                        request.getScopeType(), request.getScopeValues()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询数据权限策略详情。
     *
     * @param id
     *        策略编码
     * @return 数据权限策略详情
     */
    @Operation(summary = "查询数据权限策略详情")
    @AuditLog(module = "auth-data-permission", action = "detail", targetType = "data-permission")
    @GetMapping("/{id}")
    public ResponseEntity<DataPermissionPolicyInfraResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/data-permission-policies/{id} findById id={}", id);
        DataPermissionPolicyAppDto result = dataPermissionPolicyAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 分页查询数据权限策略。
     *
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     * @param roleId
     *        角色编码筛选
     * @param resourceId
     *        资源编码筛选
     * @return 数据权限策略分页结果
     */
    @Operation(summary = "分页查询数据权限策略")
    @AuditLog(module = "auth-data-permission", action = "page", targetType = "data-permission")
    @GetMapping
    public ResponseEntity<DataPermissionPolicyPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String roleId,
            @RequestParam(required = false) String resourceId) {
        LogUtils.interfaceLog(
                "接口调用 GET /api/admin/data-permission-policies page page={} size={} roleId={} resourceId={}", page, size,
                roleId, resourceId);
        PageResult<DataPermissionPolicyAppDto> resultPage = dataPermissionPolicyAdminService
                .page(new Pageable(page, size), roleId, resourceId, currentUserId());
        List<DataPermissionPolicyInfraResult> records = resultPage.getRecords().stream()
                .map(DataPermissionPolicyAdminInfraController::toResponse).toList();
        return ResponseEntity.ok(new DataPermissionPolicyPageInfraResult(records, resultPage.getTotal(),
                resultPage.getPage(), resultPage.getSize()));
    }

    /**
     * 删除数据权限策略。
     *
     * @param id
     *        策略编码
     * @return 无内容响应
     */
    @Operation(summary = "删除数据权限策略")
    @AuditLog(module = "auth-data-permission", action = "delete", targetType = "data-permission")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/data-permission-policies/{id} delete id={}", id);
        dataPermissionPolicyAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 批量导入数据权限策略。
     *
     * @param request
     *        批量导入请求
     * @return 导入后的策略列表
     */
    @Operation(summary = "批量导入数据权限策略")
    @AuditLog(module = "auth-data-permission", action = "import", targetType = "data-permission")
    @PostMapping("/import")
    public ResponseEntity<List<DataPermissionPolicyInfraResult>> importPolicies(
            @Valid @RequestBody DataPermissionPolicyImportInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/data-permission-policies/import import count={}",
                request.getPolicies() == null ? 0 : request.getPolicies().size());
        List<CreateDataPermissionPolicyAppDto> commands = request.getPolicies().stream()
                .map(item -> new CreateDataPermissionPolicyAppDto(item.getId(), item.getRoleId(), item.getResourceId(),
                        item.getScopeType(), item.getScopeValues()))
                .toList();
        List<DataPermissionPolicyAppDto> results = dataPermissionPolicyAdminService
                .importPolicies(new ImportDataPermissionPoliciesAppDto(commands), currentUserId());
        return ResponseEntity.ok(results.stream().map(DataPermissionPolicyAdminInfraController::toResponse).toList());
    }

    /**
     * 查询数据权限策略影响面。
     *
     * @param scopeType
     *        策略类型
     * @param scopeValue
     *        作用域值
     * @return 影响面预览结果
     */
    @Operation(summary = "查询数据权限策略影响面")
    @AuditLog(module = "auth-data-permission", action = "previewImpact", targetType = "data-permission")
    @GetMapping("/impact")
    public ResponseEntity<DataPermissionPolicyImpactInfraResult> previewImpact(@RequestParam String scopeType,
            @RequestParam String scopeValue) {
        LogUtils.interfaceLog(
                "接口调用 GET /api/admin/data-permission-policies/impact previewImpact scopeType={} scopeValue={}",
                scopeType, scopeValue);
        DataPermissionPolicyImpactAppDto result = dataPermissionPolicyAdminService.previewImpact(scopeType, scopeValue,
                currentUserId());
        List<DataPermissionPolicyInfraResult> policies = result.policies().stream()
                .map(DataPermissionPolicyAdminInfraController::toResponse).toList();
        return ResponseEntity
                .ok(new DataPermissionPolicyImpactInfraResult(result.scopeType(), result.scopeValue(), policies));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static DataPermissionPolicyInfraResult toResponse(DataPermissionPolicyAppDto result) {
        return new DataPermissionPolicyInfraResult(result.getId(), result.getRoleId(), result.getResourceId(),
                result.getScopeType(), result.getScopeValues(), result.getCreatedBy(), result.getUpdatedBy(),
                result.getCreatedAt(), result.getUpdatedAt());
    }

}
