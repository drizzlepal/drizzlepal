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

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.resume.application.ProjectService;
import com.drizzlepal.domains.resume.application.command.CreateProjectCommand;
import com.drizzlepal.domains.resume.application.command.UpdateProjectCommand;
import com.drizzlepal.domains.resume.application.exception.CurrentUserNotFoundException;
import com.drizzlepal.domains.resume.application.result.ProjectResult;
import com.drizzlepal.domains.resume.infrastructure.controller.dto.ProjectRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.dto.ProjectResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 个人项目经历 HTTP 控制器（/api/resumes/projects 子资源）。 */
@Tag(name = "个人项目经历")
@RestController
@RequestMapping("/api/resumes/projects")
public class ProjectController extends AbstractInfrastructureController {

    private final ProjectService projectService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 ProjectController。
     *
     * @param projectService
     *        项目经历应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ProjectController(ProjectService projectService, TokenContextProvider tokenContextProvider) {
        this.projectService = projectService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 查询个人项目经历列表。
     *
     * @return 项目经历列表
     */
    @Operation(summary = "查询个人项目经历列表")
    @GetMapping
    public ResponseEntity<List<ProjectResponse>> list() {
        LogUtils.interfaceLog("接口调用 GET /api/resumes/projects list");
        return ResponseEntity
                .ok(projectService.list(currentUserId()).stream().map(this::toProjectResponse).toList());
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
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/resumes/projects create name={}", request.getName());
        CreateProjectCommand command = new CreateProjectCommand(request.getName(), request.getOrganization(),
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
    public ResponseEntity<ProjectResponse> update(@PathVariable String id, @Valid @RequestBody ProjectRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/projects/{id} update id={} name={}", id, request.getName());
        UpdateProjectCommand command = new UpdateProjectCommand(id, request.getName(), request.getOrganization(),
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
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundException::new);
    }

    private ProjectResponse toProjectResponse(ProjectResult result) {
        return new ProjectResponse(result.getId(), result.getName(), result.getOrganization(), result.getRole(),
                result.getStartDate(), result.getEndDate(), result.getTechStack(), result.getHighlights(),
                result.getDescription(), result.getCreatedAt());
    }

}
