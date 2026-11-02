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
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.resume.application.dto.CreateKnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.KnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateKnowledgeAppDto;
import com.drizzlepal.domains.resume.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppService;
import com.drizzlepal.domains.resume.infrastructure.controller.request.KnowledgeInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.response.KnowledgeInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 个人知识条目 HTTP 控制器（/api/resumes/knowledge 子资源）。 */
@Tag(name = "个人知识条目")
@RestController
@RequestMapping("/api/resumes/knowledge")
public class KnowledgeInfraController implements InfrastructureController {

    private final KnowledgeAppService knowledgeService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 KnowledgeInfraController。
     *
     * @param knowledgeService
     *        知识条目应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public KnowledgeInfraController(KnowledgeAppService knowledgeService, TokenContextProvider tokenContextProvider) {
        this.knowledgeService = knowledgeService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 查询个人知识条目列表。
     *
     * @param keyword
     *        关键字（匹配标题）
     * @param skillId
     *        关联技能 ID
     * @return 知识条目列表
     */
    @Operation(summary = "查询个人知识条目列表")
    @AuditLog(module = "resume-knowledge", action = "list", targetType = "knowledge")
    @GetMapping
    public ResponseEntity<List<KnowledgeInfraResult>> list(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) String skillId) {
        LogUtils.interfaceLog("接口调用 GET /api/resumes/knowledge list keyword={} skillId={}", keyword, skillId);
        return ResponseEntity.ok(knowledgeService.list(keyword, skillId, currentUserId()).stream()
                .map(this::toKnowledgeResponse).toList());
    }

    /**
     * 创建个人知识条目。
     *
     * @param request
     *        创建请求
     * @return 创建后的知识条目
     */
    @Operation(summary = "创建个人知识条目")
    @AuditLog(module = "resume-knowledge", action = "create", targetType = "knowledge")
    @PostMapping
    public ResponseEntity<KnowledgeInfraResult> create(@Valid @RequestBody KnowledgeInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/resumes/knowledge create title={}", request.getTitle());
        CreateKnowledgeAppDto command = new CreateKnowledgeAppDto(request.getTitle(), request.getSummary(),
                request.getBody(), request.getBodyFormat(), request.getSkillIds());
        return ResponseEntity.ok(toKnowledgeResponse(knowledgeService.create(command, currentUserId())));
    }

    /**
     * 更新个人知识条目。
     *
     * @param id
     *        知识条目 ID
     * @param request
     *        更新请求
     * @return 更新后的知识条目
     */
    @Operation(summary = "更新个人知识条目")
    @AuditLog(module = "resume-knowledge", action = "update", targetType = "knowledge")
    @PutMapping("/{id}")
    public ResponseEntity<KnowledgeInfraResult> update(@PathVariable String id,
            @Valid @RequestBody KnowledgeInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/resumes/knowledge/{id} update id={} title={}", id, request.getTitle());
        UpdateKnowledgeAppDto command = new UpdateKnowledgeAppDto(id, request.getTitle(), request.getSummary(),
                request.getBody(), request.getBodyFormat(), request.getSkillIds());
        return ResponseEntity.ok(toKnowledgeResponse(knowledgeService.update(command, currentUserId())));
    }

    /**
     * 删除个人知识条目（含技能关联清理）。
     *
     * @param id
     *        知识条目 ID
     * @return 空响应
     */
    @Operation(summary = "删除个人知识条目")
    @AuditLog(module = "resume-knowledge", action = "delete", targetType = "knowledge")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/resumes/knowledge/{id} delete id={}", id);
        knowledgeService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    private KnowledgeInfraResult toKnowledgeResponse(KnowledgeAppDto result) {
        return new KnowledgeInfraResult(result.getId(), result.getTitle(), result.getSummary(), result.getBody(),
                result.getBodyFormat(), result.getSkillIds(), result.getCreatedAt());
    }

}
