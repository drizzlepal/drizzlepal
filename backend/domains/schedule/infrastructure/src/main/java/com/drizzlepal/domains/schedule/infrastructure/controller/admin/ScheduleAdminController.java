package com.drizzlepal.domains.schedule.infrastructure.controller.admin;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminService;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.SchedulePageResponse;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.ScheduleResponse;
import com.drizzlepal.domains.schedule.infrastructure.controller.dto.ScheduleTagResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "日程管理")
@RestController
@RequestMapping("/api/admin/schedules")
public class ScheduleAdminController extends AbstractInfrastructureController {

    private final ScheduleAdminService scheduleAdminService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造日程管理控制器。
     *
     * @param scheduleAdminService
     *        日程管理服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ScheduleAdminController(ScheduleAdminService scheduleAdminService,
            TokenContextProvider tokenContextProvider) {
        this.scheduleAdminService = scheduleAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Operation(summary = "查询日程详情")
    @GetMapping("/{id}")
    public ResponseEntity<ScheduleResponse> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/schedules/{id} findById id={}", id);
        return ResponseEntity.ok(toResponse(scheduleAdminService.findById(id, currentOperatorId())));
    }

    /**
     * 分页查询日程。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param keyword
     *        标题关键字
     * @param ownerId
     *        归属人标识
     * @param startTime
     *        起始时间
     * @param endTime
     *        结束时间
     * @param tagIds
     *        标签标识列表
     * @return 日程分页响应
     */
    @Operation(summary = "分页查询日程")
    @GetMapping
    public ResponseEntity<SchedulePageResponse> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String ownerId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) List<String> tagIds) {
        LogUtils.interfaceLog(
                "接口调用 GET /api/admin/schedules page page={} size={} keyword={} ownerId={} startTime={} endTime={} "
                        + "tagIds={}",
                page, size, keyword, ownerId, startTime, endTime, tagIds);
        PageResult<ScheduleResult> result = scheduleAdminService.page(new Pageable(page, size), keyword, ownerId,
                startTime, endTime, tagIds, currentOperatorId());
        return ResponseEntity.ok(new SchedulePageResponse(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 删除日程。
     *
     * @param id
     *        日程标识
     * @return 无内容响应
     */
    @Operation(summary = "删除日程")
    @AuditLog(module = "schedule", action = "delete", targetType = "schedule")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/schedules/{id} delete id={}", id);
        scheduleAdminService.delete(id, currentOperatorId());
        return ResponseEntity.noContent().build();
    }

    private String currentOperatorId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private ScheduleResponse toResponse(ScheduleResult result) {
        List<ScheduleTagResponse> tags = result.getTags().stream().map(tag -> new ScheduleTagResponse(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ScheduleResponse(result.getId(), result.getOwnerId(), result.getTitle(), result.getDescription(),
                result.getStartTime(), result.getEndTime(), result.isAllDay(), result.getLocation(),
                result.getPriority(), result.getStatus(), tags);
    }

}
