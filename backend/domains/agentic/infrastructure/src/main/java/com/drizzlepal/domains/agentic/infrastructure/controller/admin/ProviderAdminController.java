package com.drizzlepal.domains.agentic.infrastructure.controller.admin;

import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;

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

import com.drizzlepal.domains.agentic.application.admin.ProviderAdminService;
import com.drizzlepal.domains.agentic.application.admin.command.CreateProviderCommand;
import com.drizzlepal.domains.agentic.application.admin.command.UpdateProviderCommand;
import com.drizzlepal.domains.agentic.application.admin.result.ProviderResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.agentic.infrastructure.controller.admin.dto.ProviderCreateRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.admin.dto.ProviderPageResponse;
import com.drizzlepal.domains.agentic.infrastructure.controller.admin.dto.ProviderResponse;
import com.drizzlepal.domains.agentic.infrastructure.controller.admin.dto.ProviderUpdateRequest;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 提供商管理控制器。 */
@Tag(name = "提供商管理")
@RestController
@RequestMapping("/api/agentic/providers")
public class ProviderAdminController extends AbstractInfrastructureController {

    private final ProviderAdminService providerAdminService;
    private final TokenContextProvider tokenContextProvider;

    public ProviderAdminController(ProviderAdminService providerAdminService,
                                   TokenContextProvider tokenContextProvider) {
        this.providerAdminService = providerAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @Operation(summary = "创建提供商")
    @PostMapping
    public ResponseEntity<ProviderResult> create(@Valid @RequestBody ProviderCreateRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/agentic/providers create name={}", request.getName());
        ProviderResult result = providerAdminService.create(
                new CreateProviderCommand(
                        request.name(),
                        request.baseUrl(),
                        request.apiKey(),
                        request.defaultModel()),
                currentUserId());
        return ResponseEntity.ok(result);
    }

    @Override
    @Operation(summary = "更新提供商")
    @PutMapping("/{id}")
    public ResponseEntity<ProviderResult> update(@PathVariable String id,
                                                 @Valid @RequestBody ProviderUpdateRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/agentic/providers/{id} update id={}", id);
        ProviderResult result = providerAdminService.update(
                new UpdateProviderCommand(
                        request.name(),
                        request.baseUrl(),
                        request.apiKey(),
                        request.defaultModel()),
                currentUserId());
        return ResponseEntity.ok(result);
    }

    @Override
    @Operation(summary = "查询提供商详情")
    @GetMapping("/{id}")
    public ResponseEntity<ProviderResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/providers/{id} findById id={}", id);
        ProviderResult result = providerAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(result);
    }

    @Override
    @Operation(summary = "查询所有提供商")
    @GetMapping("/all")
    public ResponseEntity<List<ProviderResult>> findAll() {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/providers/all findAll");
        List<ProviderResult> results = providerAdminService.findAll(currentUserId());
        return ResponseEntity.ok(results);
    }

    @Override
    @Operation(summary = "删除提供商")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/agentic/providers/{id} delete id={}", id);
        providerAdminService.deleteById(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "分页查询提供商")
    @GetMapping
    public ResponseEntity<ProviderPageResponse> page(@RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "10") int size,
                                                     @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/providers page page={} size={} keyword={}", page, size, keyword);
        // Note: We need to add a page method to ProviderAdminService
        // For now, we'll implement a simple version without keyword search
        List<ProviderResult> allResults = providerAdminService.findAll(currentUserId());
        int start = (page - 1) * size;
        int end = Math.min(start + size, allResults.size());
        List<ProviderResult> pageResults = allResults.subList(start, end);
        
        ProviderPageResponse response = new ProviderPageResponse();
        response.setRecords(pageResults);
        response.setTotal(allResults.size());
        response.setPage(page);
        response.setSize(size);
        return ResponseEntity.ok(response);
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static ProviderResponse toResponse(ProviderResult result) {
        return new ProviderResponse(result.getId(), result.getName(), result.getBaseUrl(), result.getDefaultModel(),
                result.getEnabled(), result.getCreatedBy(), result.getCreatedAt(), result.getUpdatedBy(), result.getUpdatedAt());
    }
}