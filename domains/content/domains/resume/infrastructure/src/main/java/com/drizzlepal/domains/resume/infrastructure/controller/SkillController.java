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

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.resume.application.KnowledgeService;
import com.drizzlepal.domains.resume.application.SkillService;
import com.drizzlepal.domains.resume.application.command.CreateSkillCommand;
import com.drizzlepal.domains.resume.application.command.UpdateSkillCommand;
import com.drizzlepal.domains.resume.application.exception.CurrentUserNotFoundException;
import com.drizzlepal.domains.resume.application.result.KnowledgeResult;
import com.drizzlepal.domains.resume.application.result.SkillResult;
import com.drizzlepal.domains.resume.infrastructure.controller.dto.KnowledgeResponse;
import com.drizzlepal.domains.resume.infrastructure.controller.dto.SkillRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.dto.SkillResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 个人技能 HTTP 控制器（/api/resumes/skills 子资源）。 */
@Tag(name = "个人技能")
@RestController
@RequestMapping("/api/resumes/skills")
public class SkillController extends AbstractInfrastructureController {

    private final SkillService skillService;

    private final KnowledgeService knowledgeService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 SkillController。
     *
     * @param skillService
     *        技能应用服务
     * @param knowledgeService
     *        知识条目应用服务（查询技能关联知识）
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public SkillController(SkillService skillService, KnowledgeService knowledgeService,
            TokenContextProvider tokenContextProvider) {
        this.skillService = skillService;
        this.knowledgeService = knowledgeService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 查询个人技能列表。
     *
     * @param keyword
     *        关键字（匹配技能名称）
     * @param category
     *        技能类别
     * @return 技能列表
     */
    @Operation(summary = "查询个人技能列表")
    @GetMapping
    public ResponseEntity<List<SkillResponse>> list(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        LogUtils.interfaceLog("接口调用 GET /api/resumes/skills list keyword={} category={}", keyword, category);
        return ResponseEntity
                .ok(skillService.list(keyword, category, currentUserId()).stream().map(this::toSkillResponse)
                        .toList());
    }

    /**
     * 创建个人技能。
     *
     * @param request
     *        创建请求
     * @return 创建后的技能
     */
    @Operation(summary = "创建个人技能")
    @AuditLog(module = "resume-skill", action = "create", targetType = "skill")
    @PostMapping
    public ResponseEntity<SkillResponse> create(@Valid @RequestBody SkillRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/resumes/skills create name={}", request.getName());
        CreateSkillCommand command = new CreateSkillCommand(request.getName(), request.getCategory(),
                request.getProficiency(), request.getYears(), request.getDescription());
        return ResponseEntity.ok(toSkillResponse(skillService.create(command, currentUserId())));
    }

    /**
     * 更新个人技能。
     *
     * @param id
     *        技能 ID
     * @param request
     *        更新请求
     * @return 更新后的技能
     */
    @Operation(summary = "更新个人技能")
    @AuditLog(module = "resume-skill", action = "update", targetType = "skill")
    @PutMapping("/{id}")
    public ResponseEntity<SkillResponse> update(@PathVariable String id, @Valid @RequestBody SkillRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/skills/{id} update id={} name={}", id, request.getName());
        UpdateSkillCommand command = new UpdateSkillCommand(id, request.getName(), request.getCategory(),
                request.getProficiency(), request.getYears(), request.getDescription());
        return ResponseEntity.ok(toSkillResponse(skillService.update(command, currentUserId())));
    }

    /**
     * 删除个人技能（含简历引用与知识关联清理）。
     *
     * @param id
     *        技能 ID
     * @return 空响应
     */
    @Operation(summary = "删除个人技能")
    @AuditLog(module = "resume-skill", action = "delete", targetType = "skill")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/resumes/skills/{id} delete id={}", id);
        skillService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 查询技能关联的知识条目列表。
     *
     * @param id
     *        技能 ID
     * @return 知识条目列表
     */
    @Operation(summary = "查询技能关联知识条目")
    @GetMapping("/{id}/knowledge")
    public ResponseEntity<List<KnowledgeResponse>> listKnowledge(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/resumes/skills/{id}/knowledge listKnowledge id={}", id);
        String ownerId = currentUserId();
        skillService.findById(id, ownerId);
        return ResponseEntity
                .ok(knowledgeService.list(null, id, ownerId).stream().map(this::toKnowledgeResponse).toList());
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundException::new);
    }

    private SkillResponse toSkillResponse(SkillResult result) {
        return new SkillResponse(result.getId(), result.getName(), result.getCategory(), result.getProficiency(),
                result.getYears(), result.getDescription(), result.getKnowledgeIds(), result.getCreatedAt());
    }

    private KnowledgeResponse toKnowledgeResponse(KnowledgeResult result) {
        return new KnowledgeResponse(result.getId(), result.getTitle(), result.getSummary(), result.getBody(),
                result.getBodyFormat(), result.getSkillIds(), result.getCreatedAt());
    }

}
