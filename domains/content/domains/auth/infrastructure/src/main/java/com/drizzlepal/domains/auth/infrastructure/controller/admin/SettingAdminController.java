package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.admin.SettingAdminService;
import com.drizzlepal.domains.auth.application.admin.command.CreateSettingCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateSettingTagsCommand;
import com.drizzlepal.domains.auth.application.admin.result.SettingResult;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.CreateSettingRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.SettingResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.UpdateSettingRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.UpdateSettingTagsRequest;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "设置项管理")
@RestController
@RequestMapping("/api/admin/settings")
public class SettingAdminController extends AbstractInfrastructureController {

    private final SettingAdminService settingAdminService;

    private final TokenContextProvider tokenContextProvider;

    public SettingAdminController(SettingAdminService settingAdminService, TokenContextProvider tokenContextProvider) {
        this.settingAdminService = settingAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 查询所有设置项。
     *
     * @return 设置项列表
     */
    @Operation(summary = "查询所有设置项")
    @GetMapping
    public ResponseEntity<List<SettingResponse>> findAll() {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 GET /api/admin/settings operatorId={}", userId);
        List<SettingResponse> responses = settingAdminService.findAll(userId).stream().map(SettingResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    /**
     * 根据 ID 查询设置项。
     *
     * @param id
     *        设置项编码
     * @return 设置项响应
     */
    @Operation(summary = "根据 ID 查询设置项")
    @GetMapping("/{id}")
    public ResponseEntity<SettingResponse> findById(@PathVariable String id) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 GET /api/admin/settings/{} operatorId={}", id, userId);
        SettingResult result = settingAdminService.findById(id, userId);
        return ResponseEntity.ok(SettingResponse.from(result));
    }

    /**
     * 创建设置项。
     *
     * @param request
     *        创建请求
     * @return 创建后的设置项响应
     */
    @Operation(summary = "创建设置项")
    @PostMapping
    public ResponseEntity<SettingResponse> create(@RequestBody CreateSettingRequest request) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 POST /api/admin/settings code={} operatorId={}", request.code(), userId);
        CreateSettingCommand command = new CreateSettingCommand(request.code(), request.name(), request.description(),
                request.settingType(), request.options(), request.placeholder(), request.required(), request.sort());
        SettingResult result = settingAdminService.create(command, userId);
        return ResponseEntity.ok(SettingResponse.from(result));
    }

    /**
     * 更新设置项。
     *
     * @param id
     *        设置项编码
     * @param request
     *        更新请求
     * @return 更新后的设置项响应
     */
    @Operation(summary = "更新设置项")
    @PutMapping("/{id}")
    public ResponseEntity<SettingResponse> update(@PathVariable String id, @RequestBody UpdateSettingRequest request) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/settings/{} operatorId={}", id, userId);
        UpdateSettingCommand command = new UpdateSettingCommand(id, request.name(), request.description(),
                request.settingType(), request.options(), request.placeholder(), request.required(), request.sort());
        SettingResult result = settingAdminService.update(command, userId);
        return ResponseEntity.ok(SettingResponse.from(result));
    }

    /**
     * 删除设置项。
     *
     * @param id
     *        设置项编码
     * @return 无内容响应
     */
    @Operation(summary = "删除设置项")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/settings/{} operatorId={}", id, userId);
        settingAdminService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * 获取设置项标签。
     *
     * @param id
     *        设置项编码
     * @return 标签 ID 列表
     */
    @Operation(summary = "获取设置项标签")
    @GetMapping("/{id}/tags")
    public ResponseEntity<List<String>> getTags(@PathVariable String id) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 GET /api/admin/settings/{}/tags operatorId={}", id, userId);
        List<String> tagIds = settingAdminService.getTagIds(id, userId);
        return ResponseEntity.ok(tagIds);
    }

    /**
     * 更新设置项标签。
     *
     * @param id
     *        设置项编码
     * @param request
     *        更新标签请求
     * @return 无内容响应
     */
    @Operation(summary = "更新设置项标签")
    @PutMapping("/{id}/tags")
    public ResponseEntity<Void> updateTags(@PathVariable String id, @RequestBody UpdateSettingTagsRequest request) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/settings/{}/tags operatorId={}", id, userId);
        UpdateSettingTagsCommand command = new UpdateSettingTagsCommand(id, request.tagIds());
        settingAdminService.updateTags(command, userId);
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}
