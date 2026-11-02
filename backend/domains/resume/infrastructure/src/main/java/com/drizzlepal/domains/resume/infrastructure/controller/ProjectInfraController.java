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
import com.drizzlepal.domains.resume.application.dto.CreateProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateProjectAppDto;
import com.drizzlepal.domains.resume.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.resume.application.service.ProjectAppService;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ProjectInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ProjectInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 个人项目经历 HTTP 控制器（/api/resumes/projects 子资源）。 */
@Tag(name = "个人项目经历")
@RestController
@RequestMapping("/api/resumes/projects")
public class ProjectInfraController implements InfrastructureController {

    private final ProjectAppService projectService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 ProjectInfraController。
     *
     * @param projectService
     *        项目经历应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ProjectInfraController(ProjectAppService projectService, TokenContextProvider tokenContextProvider) {
        this.projectService = projectService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 查询个人项目经历列表。
     *
     * @return 项目经历列表
     */
    @Operation(summary = "查询个人项目经历列表")
    @AuditLog(module = "resume-project", action = "list", targetType = "project")
    @GetMapping
    public ResponseEntity<List<ProjectInfraResult>> list() {
        LogUtils.interfaceLog("接口调用 GET /api/resumes/projects list");
        return ResponseEntity.ok(projectService.list(currentUserId()).stream().map(this::toProjectResponse).toList());
    }

    /**
     * 创建个人项目经历。
     *
     * @param request
     *        创建请求
     * @return 创建后的项目经历
     */
    @Operation(summary = "创建个人项目经历")
    @AuditLog(module = "resume-project", action = "create", targetType = "project")
    @PostMapping
    public ResponseEntity<ProjectInfraResult> create(@Valid @RequestBody ProjectInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/resumes/projects create name={}", request.getName());
        CreateProjectAppDto command = new CreateProjectAppDto(request.getName(), request.getOrganization(),
                request.getRole(), request.getStartDate(), request.getEndDate(), request.getTechStack(),
                request.getHighlights(), request.getDescription());
        return ResponseEntity.ok(toProjectResponse(projectService.create(command, currentUserId())));
    }

    /**
     * 更新个人项目经历。
     *
     * @param id
     *        项目经历 ID
     * @param request
     *        更新请求
     * @return 更新后的项目经历
     */
    @Operation(summary = "更新个人项目经历")
    @AuditLog(module = "resume-project", action = "update", targetType = "project")
    @PutMapping("/{id}")
    public ResponseEntity<ProjectInfraResult> update(@PathVariable String id,
            @Valid @RequestBody ProjectInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/projects/{id} update id={} name={}", id, request.getName());
        UpdateProjectAppDto command = new UpdateProjectAppDto(id, request.getName(), request.getOrganization(),
                request.getRole(), request.getStartDate(), request.getEndDate(), request.getTechStack(),
                request.getHighlights(), request.getDescription());
        return ResponseEntity.ok(toProjectResponse(projectService.update(command, currentUserId())));
    }

    /**
     * 删除个人项目经历。
     *
     * @param id
     *        项目经历 ID
     * @return 空响应
     */
    @Operation(summary = "删除个人项目经历")
    @AuditLog(module = "resume-project", action = "delete", targetType = "project")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/resumes/projects/{id} delete id={}", id);
        projectService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    private ProjectInfraResult toProjectResponse(ProjectAppDto result) {
        return new ProjectInfraResult(result.getId(), result.getName(), result.getOrganization(), result.getRole(),
                result.getStartDate(), result.getEndDate(), result.getTechStack(), result.getHighlights(),
                result.getDescription(), result.getCreatedAt());
    }

}
