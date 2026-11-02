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

import com.drizzlepal.domains.auth.application.service.ResourceAppService;
import com.drizzlepal.domains.auth.application.dto.CreateResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateResourceAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.infrastructure.controller.request.ResourceCreateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.ResourceUpdateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.ResourcePageInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.ResourceInfraResult;
import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "资源管理")
@RestController
@RequestMapping("/api/admin/resources")
public class ResourceAdminInfraController implements InfrastructureController {

    private final ResourceAppService resourceAdminService;

    private final TokenContextProvider tokenContextProvider;

    public ResourceAdminInfraController(ResourceAppService resourceAdminService,
            TokenContextProvider tokenContextProvider) {
        this.resourceAdminService = resourceAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建资源。
     *
     * @param request
     *        创建请求
     * @return 创建后的资源
     */
    @Operation(summary = "创建资源")
    @AuditLog(module = "auth-resource", action = "create", targetType = "resource")
    @PostMapping
    public ResponseEntity<ResourceInfraResult> create(@Valid @RequestBody ResourceCreateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/resources create type={} name={}", request.getType(),
                request.getName());
        ResourceAppDto result = resourceAdminService.create(
                new CreateResourceAppDto(request.getId(), request.getType(), request.getName(), request.getTagId()),
                currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新资源。
     *
     * @param id
     *        资源编码
     * @param request
     *        更新请求
     * @return 更新后的资源
     */
    @Operation(summary = "更新资源")
    @AuditLog(module = "auth-resource", action = "update", targetType = "resource")
    @PutMapping("/{id}")
    public ResponseEntity<ResourceInfraResult> update(@PathVariable String id,
            @Valid @RequestBody ResourceUpdateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/resources/{id} update id={}", id);
        ResourceAppDto result = resourceAdminService.update(
                new UpdateResourceAppDto(id, request.getType(), request.getName(), request.getTagId()),
                currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询资源详情。
     *
     * @param id
     *        资源编码
     * @return 资源详情
     */
    @Operation(summary = "查询资源详情")
    @AuditLog(module = "auth-resource", action = "detail", targetType = "resource")
    @GetMapping("/{id}")
    public ResponseEntity<ResourceInfraResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/resources/{id} findById id={}", id);
        ResourceAppDto result = resourceAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询所有资源。
     *
     * @return 资源列表
     */
    @Operation(summary = "查询所有资源")
    @AuditLog(module = "auth-resource", action = "listAll", targetType = "resource")
    @GetMapping("/all")
    public ResponseEntity<List<ResourceInfraResult>> findAll() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/resources/all findAll");
        List<ResourceAppDto> results = resourceAdminService.findAll(currentUserId());
        return ResponseEntity.ok(results.stream().map(ResourceAdminInfraController::toResponse).toList());
    }

    /**
     * 分页查询资源。
     *
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     * @param keyword
     *        名称关键字
     * @return 资源分页结果
     */
    @Operation(summary = "分页查询资源")
    @AuditLog(module = "auth-resource", action = "page", targetType = "resource")
    @GetMapping
    public ResponseEntity<ResourcePageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/resources page page={} size={} keyword={}", page, size, keyword);
        PageResult<ResourceAppDto> resultPage = resourceAdminService.page(new Pageable(page, size), keyword,
                currentUserId());
        List<ResourceInfraResult> records = resultPage.getRecords().stream()
                .map(ResourceAdminInfraController::toResponse).toList();
        return ResponseEntity.ok(new ResourcePageInfraResult(records, resultPage.getTotal(), resultPage.getPage(),
                resultPage.getSize()));
    }

    /**
     * 删除资源。
     *
     * @param id
     *        资源编码
     * @return 无内容响应
     */
    @Operation(summary = "删除资源")
    @AuditLog(module = "auth-resource", action = "delete", targetType = "resource")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/resources/{id} delete id={}", id);
        resourceAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static ResourceInfraResult toResponse(ResourceAppDto result) {
        return new ResourceInfraResult(result.getId(), result.getType(), result.getName(), result.getCreatedBy(),
                result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt(), result.isBuiltIn(),
                result.getTagId());
    }

}
