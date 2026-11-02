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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.resume.application.dto.CreateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateResumeAppDto;
import com.drizzlepal.domains.resume.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.resume.application.model.ResumeQueryAppModel;
import com.drizzlepal.domains.resume.application.service.ResumeAppService;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ReplaceProjectsInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ReplaceSkillsInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ResumeCreateInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ResumeUpdateInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ProjectInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ResumePageInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ResumeInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.SkillInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 个人简历 HTTP 控制器（主档 CRUD、分页与技能/项目关联替换）。 */
@Tag(name = "个人简历")
@RestController
@RequestMapping("/api/resumes")
public class ResumeInfraController implements InfrastructureController {

    private final ResumeAppService resumeService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 ResumeInfraController。
     *
     * @param resumeService
     *        简历应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ResumeInfraController(ResumeAppService resumeService, TokenContextProvider tokenContextProvider) {
        this.resumeService = resumeService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询个人简历。
     *
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @param keyword
     *        关键字（匹配名称/目标岗位）
     * @param status
     *        简历状态
     * @return 简历分页结果
     */
    @Operation(summary = "分页查询个人简历")
    @AuditLog(module = "resume", action = "page", targetType = "resume")
    @GetMapping
    public ResponseEntity<ResumePageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        LogUtils.interfaceLog("接口调用 GET /api/resumes page page={} size={} keyword={} status={}", page, size, keyword,
                status);
        PageResult<ResumeAppDto> result = resumeService.page(new ResumeQueryAppModel(page, size, keyword, status),
                currentUserId());
        return ResponseEntity
                .ok(new ResumePageInfraResult(result.getRecords().stream().map(this::toResumeResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 创建个人简历。
     *
     * @param request
     *        创建请求
     * @return 创建后的简历
     */
    @Operation(summary = "创建个人简历")
    @AuditLog(module = "resume", action = "create", targetType = "resume")
    @PostMapping
    public ResponseEntity<ResumeInfraResult> create(@Valid @RequestBody ResumeCreateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/resumes create name={}", request.getName());
        CreateResumeAppDto command = new CreateResumeAppDto(request.getName(), request.getTargetPosition(),
                request.getTemplateId(), request.getProfile());
        return ResponseEntity.ok(toResumeResponse(resumeService.create(command, currentUserId())));
    }

    /**
     * 查询个人简历详情。
     *
     * @param id
     *        简历 ID
     * @return 简历详情
     */
    @Operation(summary = "查询个人简历详情")
    @AuditLog(module = "resume", action = "findById", targetType = "resume")
    @GetMapping("/{id}")
    public ResponseEntity<ResumeInfraResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/resumes/{id} findById id={}", id);
        return ResponseEntity.ok(toResumeResponse(resumeService.findById(id, currentUserId())));
    }

    /**
     * 更新个人简历（含状态变更）。
     *
     * @param id
     *        简历 ID
     * @param request
     *        更新请求
     * @return 更新后的简历
     */
    @Operation(summary = "更新个人简历")
    @AuditLog(module = "resume", action = "update", targetType = "resume")
    @PutMapping("/{id}")
    public ResponseEntity<ResumeInfraResult> update(@PathVariable String id,
            @Valid @RequestBody ResumeUpdateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/{id} update id={} status={}", id, request.getStatus());
        UpdateResumeAppDto command = new UpdateResumeAppDto(id, request.getName(), request.getTargetPosition(),
                request.getTemplateId(), request.getProfile(), request.getStatus());
        return ResponseEntity.ok(toResumeResponse(resumeService.update(command, currentUserId())));
    }

    /**
     * 删除个人简历（含技能/项目关联清理）。
     *
     * @param id
     *        简历 ID
     * @return 空响应
     */
    @Operation(summary = "删除个人简历")
    @AuditLog(module = "resume", action = "delete", targetType = "resume")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/resumes/{id} delete id={}", id);
        resumeService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 整体替换简历技能列表。
     *
     * @param id
     *        简历 ID
     * @param request
     *        技能标识列表
     * @return 空响应
     */
    @Operation(summary = "替换简历技能")
    @AuditLog(module = "resume", action = "replaceSkills", targetType = "resume")
    @PutMapping("/{id}/skills")
    public ResponseEntity<Void> replaceSkills(@PathVariable String id,
            @Valid @RequestBody ReplaceSkillsInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/{id}/skills replaceSkills id={} skillCount={}", id,
                request.getSkillIds() == null ? 0 : request.getSkillIds().size());
        resumeService.replaceSkills(id, request.getSkillIds(), currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 整体替换简历项目经历列表。
     *
     * @param id
     *        简历 ID
     * @param request
     *        项目经历标识列表
     * @return 空响应
     */
    @Operation(summary = "替换简历项目经历")
    @AuditLog(module = "resume", action = "replaceProjects", targetType = "resume")
    @PutMapping("/{id}/projects")
    public ResponseEntity<Void> replaceProjects(@PathVariable String id,
            @Valid @RequestBody ReplaceProjectsInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/{id}/projects replaceProjects id={} projectCount={}", id,
                request.getProjectIds() == null ? 0 : request.getProjectIds().size());
        resumeService.replaceProjects(id, request.getProjectIds(), currentUserId());
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    private ResumeInfraResult toResumeResponse(ResumeAppDto result) {
        List<SkillInfraResult> skills = result.getSkills().stream().map(this::toSkillResponse).toList();
        List<ProjectInfraResult> projects = result.getProjects().stream().map(this::toProjectResponse).toList();
        return new ResumeInfraResult(result.getId(), result.getName(), result.getTargetPosition(), result.getStatus(),
                result.getTemplateId(), result.getTemplateName(), result.getProfile(), skills, projects,
                result.getCreatedAt());
    }

    private SkillInfraResult toSkillResponse(SkillAppDto result) {
        return new SkillInfraResult(result.getId(), result.getName(), result.getCategory(), result.getProficiency(),
                result.getYears(), result.getDescription(), result.getKnowledgeIds(), result.getCreatedAt());
    }

    private ProjectInfraResult toProjectResponse(ProjectAppDto result) {
        return new ProjectInfraResult(result.getId(), result.getName(), result.getOrganization(), result.getRole(),
                result.getStartDate(), result.getEndDate(), result.getTechStack(), result.getHighlights(),
                result.getDescription(), result.getCreatedAt());
    }

}
