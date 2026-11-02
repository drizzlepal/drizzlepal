package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.repository.StaffingRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DoctorInfraResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.PageInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "医生查询（小程序）")
@RestController
@RequestMapping("/api/medgo/doctors")
public class DoctorInfraController implements InfrastructureController {

    private final StaffingQueryAppService staffingQueryService;

    /**
     * 构造医生查询控制器。
     *
     * @param staffingQueryService
     *        科室与医生查询服务
     */
    public DoctorInfraController(StaffingQueryAppService staffingQueryService) {
        this.staffingQueryService = staffingQueryService;
    }

    /**
     * 分页查询医生列表。
     *
     * @param deptId
     *        科室标识（可为空）
     * @param keyword
     *        姓名/职称关键字（可为空）
     * @param title
     *        职称筛选（可为空）
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @return 医生分页响应
     */
    @Operation(summary = "分页查询医生列表")
    @AuditLog(module = "medgo-staffing-doctor", action = "page", targetType = "doctor")
    @GetMapping
    public ResponseEntity<PageInfraResult<DoctorInfraResult>> page(@RequestParam(required = false) String deptId,
            @RequestParam(required = false) String keyword, @RequestParam(required = false) DoctorTitleDomainEnum title,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        LogUtils.interfaceLog("接口调用 GET /api/medgo/doctors page page={} size={} deptId={} keyword={} title={}", page,
                size, deptId, keyword, title);
        PageResult<DoctorAppDto> result = staffingQueryService.listDoctors(deptId, keyword, title, page, size);
        return ResponseEntity.ok(new PageInfraResult<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    @Operation(summary = "查询医生详情")
    @AuditLog(module = "medgo-staffing-doctor", action = "detail", targetType = "doctor")
    @GetMapping("/{id}")
    public ResponseEntity<DoctorInfraResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/medgo/doctors/{id} findById id={}", id);
        return ResponseEntity.ok(toResponse(staffingQueryService.getDoctor(id)));
    }

    private DoctorInfraResult toResponse(DoctorAppDto result) {
        return new DoctorInfraResult(result.getId(), result.getDeptId(), result.getDeptName(), result.getName(),
                result.getTitle().name(), result.getTitleLabel(), result.getSkills(), result.getIntro(),
                result.getAvatar(), result.getRating(), result.getBrowseCount(), result.isAccepting(),
                result.getStudioId());
    }

}