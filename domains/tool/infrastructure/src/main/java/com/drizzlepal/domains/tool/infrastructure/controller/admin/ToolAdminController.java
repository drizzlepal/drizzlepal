package com.drizzlepal.domains.tool.infrastructure.controller.admin;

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
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.tool.application.admin.ToolAdminService;
import com.drizzlepal.domains.tool.application.command.CreateToolCommand;
import com.drizzlepal.domains.tool.application.command.UpdateToolCommand;
import com.drizzlepal.domains.tool.application.result.ToolResult;
import com.drizzlepal.domains.tool.infrastructure.controller.dto.ToolCreateRequest;
import com.drizzlepal.domains.tool.infrastructure.controller.dto.ToolPageResponse;
import com.drizzlepal.domains.tool.infrastructure.controller.dto.ToolResponse;
import com.drizzlepal.domains.tool.infrastructure.controller.dto.ToolTagResponse;
import com.drizzlepal.domains.tool.infrastructure.controller.dto.ToolUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "工具管理")
@RestController
@RequestMapping("/api/admin/tools")
public class ToolAdminController extends AbstractInfrastructureController {

    private final ToolAdminService toolAdminService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造工具管理控制器。
     *
     * @param toolAdminService
     *        工具管理服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ToolAdminController(ToolAdminService toolAdminService, TokenContextProvider tokenContextProvider) {
        this.toolAdminService = toolAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /** 创建工具。 */
    @Operation(summary = "创建工具")
    @AuditLog(module = "tool", action = "create", targetType = "tool")
    @PostMapping
    public ResponseEntity<ToolResponse> create(@Valid @RequestBody ToolCreateRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/tools create code={} name={}", request.getCode(),
                request.getName());
        CreateToolCommand command = new CreateToolCommand(request.getCode(), request.getName(),
                request.getDescription(), request.getCategory(), request.getIcon(), request.getEnabled(),
                request.getSortOrder(), request.getTagIds());
        return ResponseEntity.ok(toResponse(toolAdminService.create(command, currentOperatorId())));
    }

    /** 更新工具。 */
    @Operation(summary = "更新工具")
    @AuditLog(module = "tool", action = "update", targetType = "tool")
    @PutMapping("/{id}")
    public ResponseEntity<ToolResponse> update(@PathVariable String id,
            @Valid @RequestBody ToolUpdateRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/tools/{id} update id={}", id);
        UpdateToolCommand command = new UpdateToolCommand(id, request.getName(), request.getDescription(),
                request.getCategory(), request.getIcon(), request.getEnabled(), request.getSortOrder(),
                request.getTagIds());
        return ResponseEntity.ok(toResponse(toolAdminService.update(command, currentOperatorId())));
    }

    @Operation(summary = "查询工具详情")
    @GetMapping("/{id}")
    public ResponseEntity<ToolResponse> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tools/{id} findById id={}", id);
        return ResponseEntity.ok(toResponse(toolAdminService.findById(id, currentOperatorId())));
    }

    /**
     * 分页查询工具（含停用）。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param keyword
     *        搜索关键字
     * @param category
     *        分类过滤
     * @return 工具分页响应
     */
    @Operation(summary = "分页查询工具")
    @GetMapping
    public ResponseEntity<ToolPageResponse> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tools page page={} size={} keyword={} category={}", page, size,
                keyword, category);
        PageResult<ToolResult> result = toolAdminService.page(new Pageable(page, size), keyword, category,
                currentOperatorId());
        return ResponseEntity.ok(new ToolPageResponse(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 删除工具。
     *
     * @param id
     *        工具标识
     * @return 无内容响应
     */
    @Operation(summary = "删除工具")
    @AuditLog(module = "tool", action = "delete", targetType = "tool")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/tools/{id} delete id={}", id);
        toolAdminService.delete(id, currentOperatorId());
        return ResponseEntity.noContent().build();
    }

    private String currentOperatorId() {
        return tokenContextProvider.getUserId()
                .orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private ToolResponse toResponse(ToolResult result) {
        List<ToolTagResponse> tags = result.getTags().stream().map(tag -> new ToolTagResponse(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ToolResponse(result.getId(), result.getCode(), result.getName(), result.getDescription(),
                result.getCategory(), result.getIcon(), result.isEnabled(), result.getSortOrder(), result.isBuiltIn(),
                tags);
    }

}
