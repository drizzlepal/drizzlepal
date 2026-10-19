package com.drizzlepal.domains.schedule.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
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
import com.drizzlepal.domains.schedule.application.ScheduleService;
import com.drizzlepal.domains.schedule.application.command.CreateScheduleCommand;
import com.drizzlepal.domains.schedule.application.command.UpdateScheduleCommand;
import com.drizzlepal.domains.schedule.application.exception.CurrentUserNotFoundException;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.ScheduleCreateRequest;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.ScheduleResponse;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.ScheduleTagResponse;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.ScheduleTagTreeResponse;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.ScheduleUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "个人日程")
@RestController
@RequestMapping("/api/schedules")
public class ScheduleController extends AbstractInfrastructureController {

    private final ScheduleService scheduleService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造个人日程控制器。
     *
     * @param scheduleService
     *        日程应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ScheduleController(ScheduleService scheduleService, TokenContextProvider tokenContextProvider) {
        this.scheduleService = scheduleService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Operation(summary = "创建个人日程")
    @AuditLog(module = "schedule", action = "create", targetType = "schedule")
    @PostMapping
    public ResponseEntity<ScheduleResponse> create(@Valid @RequestBody ScheduleCreateRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/schedules create title={}", request.getTitle());
        return ResponseEntity.ok(toResponse(scheduleService.create(toCreateCommand(request), currentUserId())));
    }

    @Operation(summary = "更新个人日程")
    @AuditLog(module = "schedule", action = "update", targetType = "schedule")
    @PutMapping("/{id}")
    public ResponseEntity<ScheduleResponse> update(@PathVariable String id,
            @Valid @RequestBody ScheduleUpdateRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/schedules/{id} update id={}", id);
        return ResponseEntity.ok(toResponse(scheduleService.update(toUpdateCommand(id, request), currentUserId())));
    }

    @Operation(summary = "查询个人日程详情")
    @GetMapping("/{id}")
    public ResponseEntity<ScheduleResponse> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/schedules/{id} findById id={}", id);
        return ResponseEntity.ok(toResponse(scheduleService.findById(id, currentUserId())));
    }

    /**
     * 按时间范围查询个人日程。
     *
     * @param startTime
     *        起始时间
     * @param endTime
     *        结束时间
     * @param tagIds
     *        标签标识列表
     * @return 日程响应列表
     */
    @Operation(summary = "按时间范围查询个人日程")
    @GetMapping
    public ResponseEntity<List<ScheduleResponse>> findRange(
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) List<String> tagIds) {
        LogUtils.interfaceLog("接口调用 GET /api/schedules range startTime={} endTime={} tagIds={}", startTime, endTime,
                tagIds);
        return ResponseEntity.ok(scheduleService.findRange(currentUserId(), startTime, endTime, tagIds).stream()
                .map(this::toResponse).toList());
    }

    /**
     * 删除个人日程。
     *
     * @param id
     *        日程标识
     * @return 无内容响应
     */
    @Operation(summary = "删除个人日程")
    @AuditLog(module = "schedule", action = "delete", targetType = "schedule")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/schedules/{id} delete id={}", id);
        scheduleService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "获取日程标签类别树（含标签）")
    @GetMapping("/tags/tree")
    public ResponseEntity<List<ScheduleTagTreeResponse>> getTagTree() {
        LogUtils.interfaceLog("接口调用 GET /api/schedules/tags/tree getTagTree");
        return ResponseEntity.ok(scheduleService.getTagTree().stream().map(this::toTagTreeResponse).toList());
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundException::new);
    }

    private CreateScheduleCommand toCreateCommand(ScheduleCreateRequest request) {
        return new CreateScheduleCommand(request.getTitle(), request.getDescription(), request.getStartTime(),
                request.getEndTime(), request.isAllDay(), request.getLocation(), request.getPriority(),
                request.getStatus(), request.getTagIds());
    }

    private UpdateScheduleCommand toUpdateCommand(String id, ScheduleUpdateRequest request) {
        return new UpdateScheduleCommand(id, request.getTitle(), request.getDescription(), request.getStartTime(),
                request.getEndTime(), request.isAllDay(), request.getLocation(), request.getPriority(),
                request.getStatus(), request.getTagIds());
    }

    private ScheduleResponse toResponse(ScheduleResult result) {
        List<ScheduleTagResponse> tags = result.getTags().stream().map(tag -> new ScheduleTagResponse(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ScheduleResponse(result.getId(), result.getOwnerId(), result.getTitle(), result.getDescription(),
                result.getStartTime(), result.getEndTime(), result.isAllDay(), result.getLocation(),
                result.getPriority(), result.getStatus(), tags);
    }

    private ScheduleTagTreeResponse toTagTreeResponse(TagCategoryNode node) {
        List<ScheduleTagResponse> tags = node.getTags().stream().map(tag -> new ScheduleTagResponse(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ScheduleTagTreeResponse(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagTreeResponse).toList(), tags);
    }

}
