package com.drizzlepal.domains.agentic.infrastructure.controller;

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

import com.drizzlepal.domains.agentic.application.dto.CreateProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.ProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateProviderAppDto;
import com.drizzlepal.domains.agentic.application.service.ProviderAppService;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.ProviderCreateInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.ProviderUpdateInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.response.ProviderPageInfraResult;
import com.drizzlepal.domains.agentic.infrastructure.controller.response.ProviderInfraResult;
import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 提供商管理控制器。 */
@Tag(name = "提供商管理")
@RestController
@RequestMapping("/api/agentic/providers")
public class ProviderAdminInfraController implements InfrastructureController {

    private final ProviderAppService providerAdminService;
    private final TokenContextProvider tokenContextProvider;

    public ProviderAdminInfraController(ProviderAppService providerAdminService,
            TokenContextProvider tokenContextProvider) {
        this.providerAdminService = providerAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建提供商。
     *
     * @param request
     *        创建提供商请求
     * @return 提供商响应
     */
    @Operation(summary = "创建提供商")
    @AuditLog(module = "agentic-provider", action = "create", targetType = "provider")
    @PostMapping
    public ResponseEntity<ProviderAppDto> create(@Valid @RequestBody ProviderCreateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/agentic/providers create name={}", request.getName());
        ProviderAppDto result = providerAdminService.create(new CreateProviderAppDto(request.getName(),
                request.getBaseUrl(), request.getApiKey(), request.getDefaultModel()), currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 更新提供商。
     *
     * @param id
     *        提供商ID
     * @param request
     *        更新提供商请求
     * @return 提供商响应
     */
    @Operation(summary = "更新提供商")
    @AuditLog(module = "agentic-provider", action = "update", targetType = "provider")
    @PutMapping("/{id}")
    public ResponseEntity<ProviderAppDto> update(@PathVariable String id,
            @Valid @RequestBody ProviderUpdateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/agentic/providers/{id} update id={}", id);
        ProviderAppDto result = providerAdminService.update(new UpdateProviderAppDto(id, request.getName(),
                request.getBaseUrl(), request.getApiKey(), request.getDefaultModel()), currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 查询提供商详情。
     *
     * @param id
     *        提供商ID
     * @return 提供商响应
     */
    @Operation(summary = "查询提供商详情")
    @AuditLog(module = "agentic-provider", action = "findById", targetType = "provider")
    @GetMapping("/{id}")
    public ResponseEntity<ProviderAppDto> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/providers/{id} findById id={}", id);
        ProviderAppDto result = providerAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 查询所有提供商。
     *
     * @return 提供商列表
     */
    @Operation(summary = "查询所有提供商")
    @AuditLog(module = "agentic-provider", action = "findAll", targetType = "provider")
    @GetMapping("/all")
    public ResponseEntity<List<ProviderAppDto>> findAll() {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/providers/all findAll");
        List<ProviderAppDto> results = providerAdminService.findAll(currentUserId());
        return ResponseEntity.ok(results);
    }

    /**
     * 删除提供商。
     *
     * @param id
     *        提供商ID
     * @return 无响应体
     */
    @Operation(summary = "删除提供商")
    @AuditLog(module = "agentic-provider", action = "delete", targetType = "provider")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/agentic/providers/{id} delete id={}", id);
        providerAdminService.deleteById(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 分页查询提供商。
     *
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     * @param keyword
     *        名称关键字
     * @return 提供商分页响应
     */
    @Operation(summary = "分页查询提供商")
    @AuditLog(module = "agentic-provider", action = "page", targetType = "provider")
    @GetMapping
    public ResponseEntity<ProviderPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/providers page page={} size={} keyword={}", page, size, keyword);
        // Note: We need to add a page method to ProviderAppService
        // For now, we'll implement a simple version without keyword search
        List<ProviderAppDto> allResults = providerAdminService.findAll(currentUserId());
        int start = (page - 1) * size;
        int end = Math.min(start + size, allResults.size());
        List<ProviderAppDto> pageResults = allResults.subList(start, end);

        ProviderPageInfraResult response = new ProviderPageInfraResult();
        response.setRecords(pageResults.stream().map(ProviderAdminInfraController::toResponse).toList());
        response.setTotal(allResults.size());
        response.setPage(page);
        response.setSize(size);
        return ResponseEntity.ok(response);
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static ProviderInfraResult toResponse(ProviderAppDto result) {
        ProviderInfraResult response = new ProviderInfraResult();
        response.setId(result.getId());
        response.setName(result.getName());
        response.setBaseUrl(result.getBaseUrl());
        response.setDefaultModel(result.getDefaultModel());
        response.setEnabled(result.getEnabled());
        response.setCreatedBy(result.getCreatedBy());
        response.setCreatedAt(result.getCreatedAt());
        response.setUpdatedBy(result.getUpdatedBy());
        response.setUpdatedAt(result.getUpdatedAt());
        return response;
    }
}