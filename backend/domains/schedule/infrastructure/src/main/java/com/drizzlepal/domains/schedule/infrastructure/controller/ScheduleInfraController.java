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

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.UpdateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.schedule.infrastructure.controller.request.ScheduleCreateInfraRequest;
import com.drizzlepal.domains.schedule.infrastructure.controller.request.ScheduleUpdateInfraRequest;
import com.drizzlepal.domains.schedule.infrastructure.controller.response.ScheduleInfraResult;
import com.drizzlepal.domains.schedule.infrastructure.controller.response.ScheduleTagInfraResult;
import com.drizzlepal.domains.schedule.infrastructure.controller.response.ScheduleTagTreeInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "个人日程")
@RestController
@RequestMapping("/api/schedules")
public class ScheduleInfraController implements InfrastructureController {

    /**
     * 日程应用服务。
     */
    private final ScheduleAppService scheduleService;

    /**
     * 令牌上下文提供者，用于获取当前操作人。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造个人日程控制器。
     *
     * @param scheduleService      日程应用服务
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ScheduleInfraController(ScheduleAppService scheduleService, TokenContextProvider tokenContextProvider) {
        this.scheduleService = scheduleService;
        this.tokenContextProvider = tokenContextProvider;
    }
    /** 创建。 */

    @Operation(summary = "创建个人日程")
    @TraceLog
    @PostMapping
    public ResponseEntity<ScheduleInfraResult> create(@Valid @RequestBody ScheduleCreateInfraRequest request) {

        return ResponseEntity.ok(toResponse(scheduleService.create(toCreateCommand(request), currentUserId())));
    }
    /** 更新。 */

    @Operation(summary = "更新个人日程")
    @TraceLog
    @PutMapping("/{id}")
    public ResponseEntity<ScheduleInfraResult> update(@PathVariable String id,
            @Valid @RequestBody ScheduleUpdateInfraRequest request) {

        return ResponseEntity.ok(toResponse(scheduleService.update(toUpdateCommand(id, request), currentUserId())));
    }
    /** 按ID查询。 */

    @Operation(summary = "查询个人日程详情")
    @TraceLog
    @GetMapping("/{id}")
    public ResponseEntity<ScheduleInfraResult> findById(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(scheduleService.findById(id, currentUserId())));
    }

    /**
     * 按时间范围查询个人日程。
     *
     * @param startTime 起始时间
     * @param endTime   结束时间
     * @param tagIds    标签标识列表
     * @return 日程响应列表
     */
    @Operation(summary = "按时间范围查询个人日程")
    @TraceLog
    @GetMapping
    public ResponseEntity<List<ScheduleInfraResult>> findRange(
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) List<String> tagIds) {
        return ResponseEntity.ok(scheduleService.findRange(currentUserId(), startTime, endTime, tagIds).stream()
                .map(this::toResponse).toList());
    }

    /**
     * 删除个人日程。
     *
     * @param id 日程标识
     * @return 无内容响应
     */
    @Operation(summary = "删除个人日程")
    @TraceLog
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {

        scheduleService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }
    /** 获取标签树。 */

    @Operation(summary = "获取日程标签类别树（含标签）")
    @TraceLog
    @GetMapping("/tags/tree")
    public ResponseEntity<List<ScheduleTagTreeInfraResult>> getTagTree() {

        return ResponseEntity.ok(scheduleService.getTagTree().stream().map(this::toTagTreeResponse).toList());
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    private CreateScheduleAppDto toCreateCommand(ScheduleCreateInfraRequest request) {
        return new CreateScheduleAppDto(request.getTitle(), request.getDescription(), request.getStartTime(),
                request.getEndTime(), request.isAllDay(), request.getLocation(), request.getPriority(),
                request.getStatus(), request.getTagIds());
    }

    private UpdateScheduleAppDto toUpdateCommand(String id, ScheduleUpdateInfraRequest request) {
        return new UpdateScheduleAppDto(id, request.getTitle(), request.getDescription(), request.getStartTime(),
                request.getEndTime(), request.isAllDay(), request.getLocation(), request.getPriority(),
                request.getStatus(), request.getTagIds());
    }

    private ScheduleInfraResult toResponse(ScheduleAppDto result) {
        List<ScheduleTagInfraResult> tags = result.getTags().stream().map(tag -> new ScheduleTagInfraResult(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ScheduleInfraResult(result.getId(), result.getOwnerId(), result.getTitle(), result.getDescription(),
                result.getStartTime(), result.getEndTime(), result.isAllDay(), result.getLocation(),
                result.getPriority(), result.getStatus(), tags);
    }

    private ScheduleTagTreeInfraResult toTagTreeResponse(TagCategoryNodeDomainValueObj node) {
        List<ScheduleTagInfraResult> tags = node.getTags().stream().map(tag -> new ScheduleTagInfraResult(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ScheduleTagTreeInfraResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagTreeResponse).toList(), tags);
    }

}
