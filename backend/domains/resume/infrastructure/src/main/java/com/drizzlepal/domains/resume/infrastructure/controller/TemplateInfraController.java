package com.drizzlepal.domains.resume.infrastructure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.resume.application.dto.CreateTemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.TemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateTemplateAppDto;
import com.drizzlepal.domains.resume.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.resume.application.service.TemplateAppService;
import com.drizzlepal.domains.resume.infrastructure.controller.request.TemplateInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.response.TemplateInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 个人简历模板 HTTP 控制器（/api/resumes/templates 子资源，内置模板只读）。 */
@Tag(name = "个人简历模板")
@RestController
@RequestMapping("/api/resumes/templates")
public class TemplateInfraController implements InfrastructureController {

    private final TemplateAppService templateService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 TemplateInfraController。
     *
     * @param templateService
     *        模板应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public TemplateInfraController(TemplateAppService templateService, TokenContextProvider tokenContextProvider) {
        this.templateService = templateService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 查询内置与自定义模板列表。
     *
     * @return 模板列表
     */
    @Operation(summary = "查询简历模板列表")
    @AuditLog(module = "resume-template", action = "list", targetType = "template")
    @GetMapping
    public ResponseEntity<List<TemplateInfraResult>> list() {
        LogUtils.interfaceLog("接口调用 GET /api/resumes/templates list");
        return ResponseEntity.ok(templateService.list(currentUserId()).stream().map(this::toTemplateResponse).toList());
    }

    /**
     * 创建自定义简历模板。
     *
     * @param request
     *        创建请求
     * @return 创建后的模板
     */
    @Operation(summary = "创建自定义简历模板")
    @AuditLog(module = "resume-template", action = "create", targetType = "template")
    @PostMapping
    public ResponseEntity<TemplateInfraResult> create(@Valid @RequestBody TemplateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/resumes/templates create name={}", request.getName());
        CreateTemplateAppDto command = new CreateTemplateAppDto(request.getName(), request.getDescription(),
                request.getLayout());
        return ResponseEntity.ok(toTemplateResponse(templateService.create(command, currentUserId())));
    }

    /**
     * 更新自定义简历模板（内置模板不可修改）。
     *
     * @param id
     *        模板 ID
     * @param request
     *        更新请求
     * @return 更新后的模板
     */
    @Operation(summary = "更新自定义简历模板")
    @AuditLog(module = "resume-template", action = "update", targetType = "template")
    @PutMapping("/{id}")
    public ResponseEntity<TemplateInfraResult> update(@PathVariable String id,
            @Valid @RequestBody TemplateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/templates/{id} update id={} name={}", id, request.getName());
        UpdateTemplateAppDto command = new UpdateTemplateAppDto(id, request.getName(), request.getDescription(),
                request.getLayout());
        return ResponseEntity.ok(toTemplateResponse(templateService.update(command, currentUserId())));
    }

    /**
     * 删除自定义简历模板（内置模板不可删除）。
     *
     * @param id
     *        模板 ID
     * @return 空响应
     */
    @Operation(summary = "删除自定义简历模板")
    @AuditLog(module = "resume-template", action = "delete", targetType = "template")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/resumes/templates/{id} delete id={}", id);
        templateService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    private TemplateInfraResult toTemplateResponse(TemplateAppDto result) {
        return new TemplateInfraResult(result.getId(), result.getName(), result.getDescription(), result.getLayout(),
                result.isBuiltin(), result.getCreatedAt());
    }

}
