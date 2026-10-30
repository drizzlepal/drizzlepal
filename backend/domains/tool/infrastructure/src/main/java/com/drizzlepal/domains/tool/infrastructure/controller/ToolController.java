package com.drizzlepal.domains.tool.infrastructure.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.tool.application.service.ToolAppService;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.tool.infrastructure.controller.request.ToolExecuteRequest;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolExecuteResponse;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolPageResponse;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolResponse;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolTagResponse;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolTagTreeResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "工具")
@RestController
@RequestMapping("/api/tools")
public class ToolController implements InfrastructureController {

    private final ToolAppService toolService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造工具控制器。
     *
     * @param toolService          工具应用服务
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ToolController(ToolAppService toolService, TokenContextProvider tokenContextProvider) {
        this.toolService = toolService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页搜索启用工具。
     *
     * @param page     页码
     * @param size     每页数量
     * @param keyword  搜索关键字（名称/编码/描述）
     * @param category 分类过滤
     * @param tagIds   标签过滤
     * @return 工具分页响应
     */
    @Operation(summary = "分页搜索工具")
    @GetMapping
    public ResponseEntity<ToolPageResponse> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "24") int size, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category, @RequestParam(required = false) List<String> tagIds) {
        LogUtils.interfaceLog("接口调用 GET /api/tools page page={} size={} keyword={} category={} tagIds={}", page, size,
                keyword, category, tagIds);
        PageResult<ToolAppDto> result = toolService.page(new Pageable(page, size), keyword, category, tagIds,
                currentUserId());
        return ResponseEntity.ok(new ToolPageResponse(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /** 执行工具计算。 */
    @Operation(summary = "执行工具计算")
    @AuditLog(module = "tool", action = "execute", targetType = "tool")
    @PostMapping("/execute")
    public ResponseEntity<ToolExecuteResponse> execute(@Valid @RequestBody ToolExecuteRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/tools/execute code={}", request.getCode());
        Map<String, Object> result = toolService.execute(request.getCode(), request.getParams(), currentUserId());
        return ResponseEntity.ok(new ToolExecuteResponse(request.getCode(), result));
    }

    @Operation(summary = "获取工具标签类别树（含标签）")
    @GetMapping("/tags/tree")
    public ResponseEntity<List<ToolTagTreeResponse>> getTagTree() {
        LogUtils.interfaceLog("接口调用 GET /api/tools/tags/tree getTagTree");
        return ResponseEntity.ok(toolService.getTagTree().stream().map(this::toTagTreeResponse).toList());
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    private ToolResponse toResponse(ToolAppDto result) {
        List<ToolTagResponse> tags = result.getTags().stream().map(tag -> new ToolTagResponse(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ToolResponse(result.getId(), result.getCode(), result.getName(), result.getDescription(),
                result.getCategory(), result.getIcon(), result.isEnabled(), result.getSortOrder(), result.isBuiltIn(),
                tags);
    }

    private ToolTagTreeResponse toTagTreeResponse(TagCategoryNodeDomainValueObj node) {
        List<ToolTagResponse> tags = node.getTags().stream().map(tag -> new ToolTagResponse(tag.getId(), tag.getName(),
                tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ToolTagTreeResponse(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagTreeResponse).toList(), tags);
    }

}
