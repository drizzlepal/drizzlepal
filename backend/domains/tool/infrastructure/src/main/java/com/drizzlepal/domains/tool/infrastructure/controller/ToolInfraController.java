package com.drizzlepal.domains.tool.infrastructure.controller;

import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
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
import com.drizzlepal.domains.tool.infrastructure.controller.request.ToolExecuteInfraRequest;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolExecuteInfraResult;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolPageInfraResult;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolInfraResult;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolTagInfraResult;
import com.drizzlepal.domains.tool.infrastructure.controller.response.ToolTagTreeInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "工具")
@RestController
@RequestMapping("/api/tools")
public class ToolInfraController implements InfrastructureController {

    private final ToolAppService toolService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造工具控制器。
     *
     * @param toolService
     *        工具应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ToolInfraController(ToolAppService toolService, TokenContextProvider tokenContextProvider) {
        this.toolService = toolService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页搜索启用工具。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param keyword
     *        搜索关键字（名称/编码/描述）
     * @param category
     *        分类过滤
     * @param tagIds
     *        标签过滤
     * @return 工具分页响应
     */
    @Operation(summary = "分页搜索工具")
    @AuditLog(module = "tool", action = "page", targetType = "tool")
    @GetMapping
    public ResponseEntity<ToolPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "24") int size, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category, @RequestParam(required = false) List<String> tagIds) {
        LogUtils.interfaceLog("接口调用 GET /api/tools page page={} size={} keyword={} category={} tagIds={}", page, size,
                keyword, category, tagIds);
        PageResult<ToolAppDto> result = toolService.page(new Pageable(page, size), keyword, category, tagIds,
                currentUserId());
        return ResponseEntity.ok(new ToolPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /** 执行工具计算。 */
    @Operation(summary = "执行工具计算")
    @AuditLog(module = "tool", action = "execute", targetType = "tool")
    @PostMapping("/execute")
    public ResponseEntity<ToolExecuteInfraResult> execute(HttpServletRequest request,
            @Valid @RequestBody ToolExecuteInfraRequest requestBody) {
        LogUtils.interfaceLog("接口调用 POST /api/tools/execute code={}", requestBody.getCode());
        Map<String, Object> params = requestBody.getParams() == null ? Map.of() : requestBody.getParams();
        // 支持“查询当前客户端 IP”：若未传 ip 或传 self/current，则从请求头解析客户端 IP
        String clientIp = resolveClientIp(request);
        if (params.get("ip") == null || "self".equals(params.get("ip")) || "current".equals(params.get("ip"))) {
            params = new java.util.LinkedHashMap<>(params);
            params.put("ip", clientIp);
        }
        Map<String, Object> result = toolService.execute(requestBody.getCode(), params, currentUserId());
        return ResponseEntity.ok(new ToolExecuteInfraResult(requestBody.getCode(), result));
    }

    /**
     * 解析客户端 IP，优先 X-Forwarded-For 第一个地址，其次 X-Real-IP，最后 RemoteAddr。
     */
    private String resolveClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String xri = request.getHeader("X-Real-IP");
        if (xri != null && !xri.isBlank()) {
            return xri.trim();
        }
        return request.getRemoteAddr();
    }

    @Operation(summary = "获取工具标签类别树（含标签）")
    @AuditLog(module = "tool", action = "getTagTree", targetType = "tool")
    @GetMapping("/tags/tree")
    public ResponseEntity<List<ToolTagTreeInfraResult>> getTagTree() {
        LogUtils.interfaceLog("接口调用 GET /api/tools/tags/tree getTagTree");
        return ResponseEntity.ok(toolService.getTagTree().stream().map(this::toTagTreeResponse).toList());
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    private ToolInfraResult toResponse(ToolAppDto result) {
        List<ToolTagInfraResult> tags = result.getTags().stream().map(tag -> new ToolTagInfraResult(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ToolInfraResult(result.getId(), result.getCode(), result.getName(), result.getDescription(),
                result.getCategory(), result.getIcon(), result.isEnabled(), result.getSortOrder(), result.isBuiltIn(),
                tags);
    }

    private ToolTagTreeInfraResult toTagTreeResponse(TagCategoryNodeDomainValueObj node) {
        List<ToolTagInfraResult> tags = node.getTags().stream().map(tag -> new ToolTagInfraResult(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ToolTagTreeInfraResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagTreeResponse).toList(), tags);
    }

}
