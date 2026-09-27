package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.medgo.staffing.application.StaffingQueryService;
import com.drizzlepal.domains.medgo.staffing.application.result.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.dto.DepartmentResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "科室查询（小程序）")
@RestController
@RequestMapping("/api/medgo/departments")
public class DepartmentController extends AbstractInfrastructureController {

    private final StaffingQueryService staffingQueryService;

    /**
     * 构造科室查询控制器。
     *
     * @param staffingQueryService
     *        科室与医生查询服务
     */
    public DepartmentController(StaffingQueryService staffingQueryService) {
        this.staffingQueryService = staffingQueryService;
    }

    /**
     * 查询全科室列表（小程序端，一次取全量）。
     *
     * @return 科室响应列表
     */
    @Operation(summary = "查询全科室列表")
    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> listAll() {
        LogUtils.interfaceLog("接口调用 GET /api/medgo/departments listAll");
        List<DepartmentResponse> responses = staffingQueryService.listDepartments(1, 500).getRecords().stream()
                .map(this::toResponse).toList();
        return ResponseEntity.ok(responses);
    }

    private DepartmentResponse toResponse(DepartmentResult result) {
        return new DepartmentResponse(result.getId(), result.getName(), result.getAlias(), result.getDescription(),
                result.getSort());
    }

}